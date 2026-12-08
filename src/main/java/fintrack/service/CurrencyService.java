package fintrack.service;

import fintrack.exception.CurrencyServiceException;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts UZS amounts to other currencies using open.er-api.com.
 * Rates are cached for one hour; async conversion runs on an ExecutorService
 * so the GUI thread is never blocked.
 */
public class CurrencyService {

    private static final String BASE = "UZS";
    private static final String DEFAULT_URL = "https://open.er-api.com/v6/latest/" + BASE;
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final Duration CACHE_TTL = Duration.ofHours(1);

    private static final Pattern RATES_BLOCK = Pattern.compile("\"rates\"\\s*:\\s*\\{([^}]*)\\}");
    private static final Pattern RATE_ENTRY =
            Pattern.compile("\"([A-Za-z]{3})\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)");
    private static final Pattern SUCCESS = Pattern.compile("\"result\"\\s*:\\s*\"success\"");

    private final HttpClient client;
    private final URI uri;
    private final ExecutorService executor;

    private final Map<String, BigDecimal> cache = new ConcurrentHashMap<>();
    private volatile Instant fetchedAt = Instant.MIN;
    private final Object refreshLock = new Object();

    public CurrencyService() {
        this(DEFAULT_URL);
    }

    /** Package-private: lets tests point the service at another URL. */
    CurrencyService(String url) {
        this.uri = URI.create(url);
        this.client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        this.executor = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "currency-service");
            t.setDaemon(true); // never keeps the app alive on exit
            return t;
        });
    }

    /** UZS -> currency rate (1 UZS = rate units of currency). */
    public BigDecimal getRate(String currency) throws CurrencyServiceException {
        if (currency == null || currency.isBlank()) {
            throw new CurrencyServiceException("Currency code must not be empty.");
        }
        String code = currency.trim().toUpperCase(Locale.ROOT);
        if (BASE.equals(code)) {
            return BigDecimal.ONE;
        }
        refreshIfStale();
        BigDecimal rate = cache.get(code);
        if (rate == null) {
            throw new CurrencyServiceException("Unknown currency: " + code);
        }
        return rate;
    }

    /** Converts an amount in UZS to the given currency, rounded to 2 decimals. */
    public BigDecimal convert(BigDecimal amountUzs, String currency) throws CurrencyServiceException {
        if (amountUzs == null) {
            throw new CurrencyServiceException("Amount must not be null.");
        }
        return amountUzs.multiply(getRate(currency)).setScale(2, RoundingMode.HALF_UP);
    }

    /** Same as {@link #convert} but off the calling thread. Failures arrive as CompletionException(cause). */
    public CompletableFuture<BigDecimal> convertAsync(BigDecimal amountUzs, String currency) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return convert(amountUzs, currency);
            } catch (CurrencyServiceException e) {
                throw new CompletionException(e);
            }
        }, executor);
    }

    /** Stops the executor. Call when the application closes. */
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    // ---- internals ----

    private boolean isStale() {
        return cache.isEmpty() || Duration.between(fetchedAt, Instant.now()).compareTo(CACHE_TTL) > 0;
    }

    private void refreshIfStale() throws CurrencyServiceException {
        if (!isStale()) {
            return;
        }
        synchronized (refreshLock) {
            if (!isStale()) { // another thread already refreshed
                return;
            }
            Map<String, BigDecimal> fresh = parseRates(fetchJson());
            cache.putAll(fresh);
            fetchedAt = Instant.now();
        }
    }

    private String fetchJson() throws CurrencyServiceException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new CurrencyServiceException(
                        "Exchange rate server returned HTTP " + response.statusCode() + ".");
            }
            return response.body();
        } catch (IOException e) { // includes timeouts and no connection
            throw new CurrencyServiceException(
                    "Could not reach the exchange rate server. Check your internet connection.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CurrencyServiceException("Exchange rate request was interrupted.", e);
        }
    }

    /** Extracts the "rates" object from the API JSON. Regex only, no extra libraries. */
    static Map<String, BigDecimal> parseRates(String json) throws CurrencyServiceException {
        if (json == null || !SUCCESS.matcher(json).find()) {
            throw new CurrencyServiceException("Exchange rate server did not report success.");
        }
        Matcher block = RATES_BLOCK.matcher(json);
        if (!block.find()) {
            throw new CurrencyServiceException("Exchange rate response has no \"rates\" section.");
        }
        Map<String, BigDecimal> rates = new HashMap<>();
        Matcher entry = RATE_ENTRY.matcher(block.group(1));
        while (entry.find()) {
            rates.put(entry.group(1).toUpperCase(Locale.ROOT), new BigDecimal(entry.group(2)));
        }
        if (rates.isEmpty()) {
            throw new CurrencyServiceException("Exchange rate response contained no rates.");
        }
        return rates;
    }
}
