package fintrack.service;

import com.sun.net.httpserver.HttpServer;
import fintrack.exception.CurrencyServiceException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** No internet needed: a tiny local HTTP server plays the exchange-rate API. */
class CurrencyServiceTest {

    private static final String SAMPLE = """
            {"result":"success","base_code":"UZS",
             "rates":{"UZS":1,"USD":0.0000784,"EUR":7.2E-5,"RUB":0.0071}}""";

    private HttpServer server;
    private CurrencyService service;
    private final AtomicInteger requests = new AtomicInteger();

    @AfterEach
    void tearDown() {
        if (service != null) {
            service.shutdown();
        }
        if (server != null) {
            server.stop(0);
        }
    }

    private CurrencyService serviceReturning(int status, String body) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requests.incrementAndGet();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
        service = new CurrencyService("http://127.0.0.1:" + server.getAddress().getPort() + "/");
        return service;
    }

    @Test
    void parseRatesReadsAllEntriesIncludingExponent() throws Exception {
        Map<String, BigDecimal> rates = CurrencyService.parseRates(SAMPLE);
        assertEquals(new BigDecimal("0.0000784"), rates.get("USD"));
        assertEquals(0, new BigDecimal("0.000072").compareTo(rates.get("EUR")));
        assertEquals(4, rates.size());
    }

    @Test
    void parseRatesRejectsErrorResponse() {
        assertThrows(CurrencyServiceException.class,
                () -> CurrencyService.parseRates("{\"result\":\"error\",\"error-type\":\"unsupported-code\"}"));
    }

    @Test
    void convertRoundsToTwoDecimalsAndCachesRates() throws Exception {
        CurrencyService s = serviceReturning(200, SAMPLE);

        assertEquals(new BigDecimal("392.00"), s.convert(new BigDecimal("5000000"), "usd"));
        assertEquals(new BigDecimal("35.50"), s.convert(new BigDecimal("5000"), "RUB"));
        assertEquals(1, requests.get(), "second call must use the cache");
        assertEquals(BigDecimal.ONE, s.getRate("UZS"));
    }

    @Test
    void unknownCurrencyAndHttpErrorsThrow() throws Exception {
        CurrencyService ok = serviceReturning(200, SAMPLE);
        assertThrows(CurrencyServiceException.class, () -> ok.getRate("XYZ"));
        tearDown();

        CurrencyService broken = serviceReturning(500, "oops");
        CurrencyServiceException e = assertThrows(CurrencyServiceException.class, () -> broken.getRate("USD"));
        assertTrue(e.getMessage().contains("500"));
    }

    @Test
    void convertAsyncDeliversFailureAsCause() throws Exception {
        CurrencyService s = serviceReturning(200, SAMPLE);
        assertEquals(new BigDecimal("0.78"), s.convertAsync(new BigDecimal("10000"), "USD").get());

        ExecutionException e = assertThrows(ExecutionException.class,
                () -> s.convertAsync(BigDecimal.ONE, "XYZ").get());
        assertInstanceOf(CurrencyServiceException.class, e.getCause());
    }
}
