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
    TransactionService --> Repository : uses
    TransactionService o-- DataChangeListener : notifies
    RuntimeException <|-- InvalidTransactionException
    RuntimeException <|-- DataAccessException
    Exception <|-- CurrencyServiceException
    Exception <|-- RuntimeException
```

<!-- dao / service / ui classes are added here as each feature branch is merged -->
