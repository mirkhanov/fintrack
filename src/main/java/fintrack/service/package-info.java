/**
 * Business logic on top of model and dao (branch {@code feature/service}).
 * <ul>
 *   <li>CurrencyService: exchange rates via {@code java.net.http.HttpClient}, cached, throws CurrencyServiceException</li>
 *   <li>CsvService: import/export transactions with {@code java.nio.file.Files}</li>
 *   <li>ReportBuilder (Builder pattern): totals by category/month using streams</li>
 *   <li>Background work with {@code java.util.concurrent} (ExecutorService / ScheduledExecutorService)</li>
 * </ul>
 */
package fintrack.service;
