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
mvn test                # run tests (32 JUnit tests: model, service, DAO on in-memory SQLite, CSV, reports, currency via local HTTP server)
mvn package             # build jar into target/
```

## User guide

### Transactions
![Transactions](docs/screenshots/transactions.png)

- **Add** opens the form: choose type (income / expense), category, amount, date, description, then **Save**.
  Wrong input (empty or negative amount, future date, too long description) is shown in a message and the form stays open.
- **Edit** (or double-click a row) changes the selected transaction, **Delete** removes it after confirmation.
- Filter the list by **Month** and **Type**. Income is green, expense is red.
- The balance on top updates automatically after every change.

![Add transaction](docs/screenshots/add-dialog.png)

### Budgets
![Budgets](docs/screenshots/budgets.png)

- **Set budget**: pick an expense category, month (`YYYY-MM`) and limit. Setting it again for the same category and month replaces the limit.
- *Spent* and *Remaining* are calculated from your expenses. A budget that is exceeded turns red.

### Reports
![Reports](docs/screenshots/reports.png)

- Choose a period (**From** / **To**, both inclusive) and press **Build report**: expenses per category and the top 5 expenses.
- **Show total in** converts the total to USD, EUR, RUB or KZT using live exchange rates (needs internet; rates are cached for 1 hour). The window stays responsive while rates load.

### Menus
- **File → Export CSV / Import CSV** — `type,amount,category,date,description`. Bad rows are skipped and listed with their line number.
- **View → Dark mode**

![Dark mode](docs/screenshots/dark.png)

### Where data is stored
- `fintrack.db` (SQLite) in the folder the app is started from — data survives restarts.
- A CSV backup is written to `~/.fintrack/backup.csv` every 5 minutes and on exit.

## Package structure
| Package | Responsibility | Owner |
|---|---|---|
| `fintrack.model` | Domain classes, validation, Factory | Lead (@mirkhanov) |
| `fintrack.exception` | Custom exceptions | Lead |
| `fintrack.dao` | JDBC + SQLite, `Repository<T>`, Singleton connection | Assigned to Asad (@Asad422), implemented by Lead |
| `fintrack.service` | `TransactionService` + Observer | Lead (@mirkhanov) |
| `fintrack.service` | `CurrencyService` (java.net.http, concurrency) | Sharif (@sharifxa, pushes as @2ez2kmi) |
| `fintrack.service` | `CsvService`, `ReportBuilder`/`Report`, `AutoBackup` | Lead (assigned to Sharif) |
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
- **Singleton** — `DatabaseManager` (one shared SQLite connection)
- **Observer** — `TransactionService` notifies `DataChangeListener`s; `MainFrame` refreshes balance and tabs
- **Builder** — `ReportBuilder` (`from` / `to` / `type` → `build()`)
- **Dependency inversion** — `TransactionService` depends on `Repository<T>`, not on SQLite (tests use an in-memory fake)

## Git workflow
- `main` — stable releases only, never push directly
- `develop` — integration branch, merged via reviewed Pull Requests
- `feature/<area>` — one branch per member, PR into `develop`
- Small commits, clear messages (`Add TransactionDao.findAll`, `Fix budget boundary check`)

## Docs
- UML class diagram: [`docs/UML.md`](docs/UML.md)
- Task log: `docs/TASKS.md`
- User guide: [below](#user-guide)

## References & libraries
- [sqlite-jdbc](https://github.com/xerial/sqlite-jdbc) — SQLite JDBC driver
- [FlatLaf](https://www.formdev.com/flatlaf/) — modern Swing look and feel (theme in `src/main/resources/themes/FlatLaf.properties`)
- [JUnit 5](https://junit.org/junit5/) — tests
- [ExchangeRate-API open access](https://www.exchangerate-api.com/docs/free) — currency rates (Rates By Exchange Rate API)
