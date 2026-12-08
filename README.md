# FinTrack — Personal Finance Tracker

Desktop app (Java Swing) for tracking income and expenses, monthly budgets per category,
reports and currency conversion.

## Features
- Add / edit / delete income and expenses (amount, category, date, description)
- Monthly budget per expense category with over-budget warning
- Reports: totals per category and month, top expenses, balance
- Currency conversion using live exchange rates
- Import / export transactions as CSV
- Data stored locally in SQLite (`fintrack.db`)
- Automatic CSV backup every 5 minutes to `~/.fintrack/backup.csv`

## Requirements
- JDK 17+
- Maven 3.9+ (`brew install maven` on macOS)

## Build & run
```bash
mvn compile exec:java   # run the app
mvn test                # run tests
mvn package             # build jar into target/
```

## Package structure
| Package | Responsibility | Owner |
|---|---|---|
| `fintrack.model` | Domain classes, validation, Factory | Lead (@mirkhanov) |
| `fintrack.exception` | Custom exceptions | Lead |
| `fintrack.dao` | JDBC + SQLite, `Repository<T>`, Singleton connection | Asad (@Asad422) |
| `fintrack.service` | `TransactionService` + Observer | Lead (@mirkhanov) |
| `fintrack.service` | Currency API (java.net), CSV (java.nio), reports (streams), concurrency | Sharif (@sharifxa, pushes as @2ez2kmi) |
| `fintrack.ui` | Swing GUI, Observer | @dvltv077 |

> Sharif uses two GitHub accounts: commits are authored as **@sharifxa** (by email), pushes and PRs come from **@2ez2kmi**. Both are his.

## Java APIs used
| API | Where | Purpose |
|---|---|---|
| `java.util` collections + streams | service | reports, filtering |
| `java.sql` (JDBC) | dao | persistence in SQLite |
| `java.nio.file` | service | CSV import/export |
| `java.net.http` | service | exchange rates |
| `java.util.concurrent` | service, ui | background loading |
| `javax.swing` + FlatLaf | ui | GUI with modern theme |

## Design patterns
- **Factory** — `TransactionFactory` creates `Income`/`Expense` by type
- **Singleton** — database connection manager
- **Observer** — GUI refreshes on data change
- **Builder** — `ReportBuilder`

## Git workflow
- `main` — stable releases only, never push directly
- `develop` — integration branch, merged via reviewed Pull Requests
- `feature/<area>` — one branch per member, PR into `develop`
- Small commits, clear messages (`Add TransactionDao.findAll`, `Fix budget boundary check`)

## Docs
- UML class diagram: [`docs/UML.md`](docs/UML.md)
- Task log: `docs/TASKS.md`
- User guide: TODO

## References & libraries
- [sqlite-jdbc](https://github.com/xerial/sqlite-jdbc) — SQLite JDBC driver
- [FlatLaf](https://www.formdev.com/flatlaf/) — modern Swing look and feel (theme in `src/main/resources/themes/FlatLaf.properties`)
- [JUnit 5](https://junit.org/junit5/) — tests
- [ExchangeRate-API open access](https://www.exchangerate-api.com/docs/free) — currency rates (Rates By Exchange Rate API)
