# UML class diagram

Rendered by GitHub automatically (Mermaid). Update it in the same PR that changes classes.

```mermaid
classDiagram
    direction TB

    class Transaction {
        <<abstract>>
        -long id
        -TransactionType type
        -BigDecimal amount
        -Category category
        -LocalDate date
        -String description
        #Transaction(type, id, amount, category, date, description)
        +getType() TransactionType
        +signedAmount()* BigDecimal
        +getId() long
        +setId(long)
    }
    class Income {
        +signedAmount() BigDecimal
    }
    class Expense {
        +signedAmount() BigDecimal
    }
    class TransactionType {
        <<enumeration>>
        INCOME
        EXPENSE
    }
    class Category {
        <<enumeration>>
        SALARY
        FOOD
        ...
        +getType() TransactionType
    }
    class Budget {
        -Category category
        -YearMonth month
        -BigDecimal limit
        +isExceeded(BigDecimal spent) boolean
        +remaining(BigDecimal spent) BigDecimal
    }
    class TransactionFactory {
        <<Factory>>
        +create(type, id, amount, category, date, description)$ Transaction
    }
    class Repository~T~ {
        <<interface>>
        +save(T) T
        +update(T)
        +delete(long)
        +findById(long) Optional~T~
        +findAll() List~T~
    }
    class DatabaseManager {
        <<Singleton>>
        -DatabaseManager instance$
        -Connection connection
        +getInstance()$ DatabaseManager
        +init(String url)$
        +getConnection() Connection
        +close()
    }
    class TransactionDao {
        -DatabaseManager db
    }
    class BudgetDao {
        -DatabaseManager db
        +save(Budget)
        +find(Category, YearMonth) Optional~Budget~
        +findByMonth(YearMonth) List~Budget~
        +findAll() List~Budget~
        +delete(Category, YearMonth)
    }
    class TransactionService {
        -Repository~Transaction~ repository
        -List~DataChangeListener~ listeners
        +add(Transaction) Transaction
        +update(Transaction)
        +delete(long)
        +findAll() List~Transaction~
        +findByMonth(YearMonth) List~Transaction~
        +balance() BigDecimal
        +spent(Category, YearMonth) BigDecimal
        +addListener(DataChangeListener)
        +removeListener(DataChangeListener)
    }
    class DataChangeListener {
        <<interface>>
        +onDataChanged()
    }
    class CurrencyService {
        -Map~String,BigDecimal~ cache
        -ExecutorService executor
        +getRate(String) BigDecimal
        +convert(BigDecimal, String) BigDecimal
        +convertAsync(BigDecimal, String) CompletableFuture~BigDecimal~
        +shutdown()
    }
    class CsvService {
        +exportTo(List~Transaction~, Path)
        +importFrom(Path) ImportResult
    }
    class ReportBuilder {
        <<Builder>>
        +from(LocalDate) ReportBuilder
        +to(LocalDate) ReportBuilder
        +type(TransactionType) ReportBuilder
        +build() Report
    }
    class Report {
        +totalByCategory() Map~Category,BigDecimal~
        +totalByMonth() SortedMap~YearMonth,BigDecimal~
        +top(int) List~Transaction~
        +total() BigDecimal
        +balance() BigDecimal
    }
    class AutoBackup {
        -ScheduledExecutorService scheduler
        +start()
        +stop()
        +backupNow()
    }
    class InvalidTransactionException
    class DataAccessException
    class CurrencyServiceException
    class RuntimeException
    class Exception

    Transaction <|-- Income
    Transaction <|-- Expense
    Transaction --> TransactionType
    Transaction --> Category
    Category --> TransactionType
    Budget --> Category
    TransactionFactory ..> Transaction : creates
    Repository <|.. TransactionDao
    TransactionDao --> DatabaseManager
    BudgetDao --> DatabaseManager
    BudgetDao ..> Budget
    TransactionDao ..> TransactionFactory : rebuilds rows
    TransactionService --> Repository : uses
    TransactionService o-- DataChangeListener : notifies
    ReportBuilder ..> Report : builds
    CsvService ..> TransactionFactory : rebuilds rows
    AutoBackup --> CsvService
    CurrencyService ..> CurrencyServiceException : throws
    RuntimeException <|-- InvalidTransactionException
    RuntimeException <|-- DataAccessException
    Exception <|-- CurrencyServiceException
    Exception <|-- RuntimeException
```

## GUI layer (`fintrack.ui`)

`MainFrame` observes `TransactionService` (Observer): any add/update/delete triggers `onDataChanged()`, which refreshes the balance and all tabs.

```mermaid
classDiagram
    direction LR

    class Main {
        +main(String[])$
    }
    class MainFrame {
        -TransactionService service
        -JLabel balanceLabel
        +MainFrame(TransactionService, BudgetDao, CsvService, CurrencyService)
        +onDataChanged()
        -importCsv()
        -exportCsv()
        -setDarkMode(boolean)
    }
    class TransactionsPanel {
        ~refresh()
        -addNew()
        -editSelected()
        -deleteSelected()
    }
    class BudgetsPanel {
        -List~Budget~ budgets
        ~refresh()
    }
    class ReportsPanel {
        -buildReport()
    }
    class TransactionDialog {
        +TransactionDialog(Window, Transaction)
        +getResult() Transaction
    }
    class TransactionTableModel {
        +setTransactions(List~Transaction~)
        +getTransaction(int) Transaction
    }
    class DataChangeListener {
        <<interface>>
        +onDataChanged()
    }
    class TransactionService
    class BudgetDao
    class ReportBuilder
    class CurrencyService
    class CsvService
    class JFrame
    class JPanel
    class JDialog
    class AbstractTableModel

    JFrame <|-- MainFrame
    DataChangeListener <|.. MainFrame
    JPanel <|-- TransactionsPanel
    JPanel <|-- BudgetsPanel
    JPanel <|-- ReportsPanel
    JDialog <|-- TransactionDialog
    AbstractTableModel <|-- TransactionTableModel
    Main ..> MainFrame : creates
    Main ..> TransactionService : creates
    MainFrame *-- TransactionsPanel
    MainFrame *-- BudgetsPanel
    MainFrame *-- ReportsPanel
    TransactionsPanel *-- TransactionTableModel
    TransactionsPanel ..> TransactionDialog : opens
    MainFrame --> TransactionService
    TransactionsPanel --> TransactionService
    BudgetsPanel --> TransactionService
    ReportsPanel --> TransactionService
    ReportsPanel ..> ReportBuilder
    ReportsPanel --> CurrencyService : convertAsync
    MainFrame --> CsvService
    BudgetsPanel --> BudgetDao
    TransactionService o-- DataChangeListener : notifies
```

