# 📚 Library Management System

A desktop **Library Management System** built in **Java** with a **JavaFX** GUI, developed as an Object-Oriented Programming mini-project. It manages a book catalogue, issue/return workflows with overdue fines, role-based user accounts, and reporting — with all data persisted locally via Java serialization.

---

## ✨ Features

- **📖 Book Management** — add, update, delete, and search books by ID, title, author, or genre, with live low-stock / out-of-stock highlighting.
- **🔄 Issue & Return** — issue books to borrowers, track due dates, and process returns with automatic **overdue fine** calculation.
- **📊 Dashboard** — at-a-glance stats: total books, available/issued copies, low & out-of-stock counts, most-issued title, and stock utilization.
- **🔐 Authentication & Roles** — secure login with two roles:
  - **Librarian (Admin)** — full access, including user management.
  - **Member** — restricted access (admin tabs are hidden/disabled).
- **👥 User Management** *(admin only)* — register users, delete accounts, unlock locked accounts, with password-strength feedback.
- **🔒 Security** — hashed passwords and encrypted email storage (see `util/PasswordUtil` and `util/EncryptionUtil`).
- **📜 Transactions** — full transaction history filterable by Issued / Returned / Overdue.
- **📈 Reports & CSV Export** — summary reports, overdue listings, and one-click export of transactions to CSV.
- **💾 Persistence** — books, users, and transactions are saved to local `.dat` files between runs.

---

## 🏗️ Project Structure

```
LibraryManagement/
├── Main.java                 # JavaFX entry point & UI orchestrator (6 tabs)
├── LoginScreen.java          # Login UI
├── Book.java                 # Book entity
├── LibraryManager.java       # In-memory book operations
├── LibraryService.java       # Issue/return, fines, transactions, CSV export
├── DashboardUtil.java        # Dashboard statistics
├── FileUtil.java             # Serialization helpers
├── UIHelper.java             # Reusable JavaFX UI components/styling
│
├── model/                    # Domain models
│   ├── User.java             #   User + Role enum (LIBRARIAN / MEMBER)
│   └── Transaction.java      #   Transaction + Status enum
├── service/
│   └── UserService.java      # Registration, login, password change
├── repository/               # Data-access layer
│   ├── UserRepository.java
│   └── TransactionRepository.java
├── util/                     # Business-rule utilities
│   ├── FineCalculator.java   #   Overdue fine rules (7-day grace, ₹5/day)
│   ├── PasswordUtil.java     #   Password hashing & strength
│   └── EncryptionUtil.java   #   Email encryption
├── exceptions/               # Custom checked exceptions
│   ├── BookNotAvailableException.java
│   ├── InvalidInputException.java
│   └── InvalidLoginException.java
└── test/                     # JUnit 5 unit tests
    ├── FineCalculatorTest.java
    ├── EncryptionUtilTest.java
    └── PasswordUtilTest.java
```

The project also ships with a presentation (`LMS_Presentation.pptx`) and report (`LMS_Report_Final.pdf`).

---

## 🧩 OOP Concepts Demonstrated

- **Encapsulation** — domain models (`Book`, `User`, `Transaction`) with private state and accessors.
- **Inheritance & Polymorphism** — `Main extends Application`; custom JavaFX `TableCell` / `TableRow` overrides.
- **Abstraction** — layered architecture (model → repository → service → UI).
- **Enums** — `User.Role` and `Transaction.Status`.
- **Custom Exceptions** — dedicated checked exceptions for domain errors.
- **Collections & Streams** — filtering/aggregation of books and transactions.
- **Unit Testing** — JUnit 5 coverage of fine, password, and encryption logic.

---

## 🚀 Getting Started

### Prerequisites

- **JDK 17+** (the project uses modern `java.time` and stream APIs)
- **JavaFX SDK 26** — download from [openjfx.io](https://openjfx.io/)
  > The included VS Code config references `C:/Program Files/javafx-sdk-26/lib/*.jar`. Adjust the path below to match your install.

### Compile

From the `LibraryManagement` directory:

```bash
javac --module-path "C:/Program Files/javafx-sdk-26/lib" \
      --add-modules javafx.controls \
      -d out $(find . -name "*.java" -not -path "./test/*")
```

> On Windows PowerShell, replace the `$(find ...)` part with an explicit file list or compile from your IDE.

### Run

```bash
java --module-path "C:/Program Files/javafx-sdk-26/lib" \
     --add-modules javafx.controls \
     -cp out Main
```

Or simply open the folder in **VS Code** (with the Java + JavaFX setup) or **IntelliJ IDEA** and run `Main`.

### Run Tests

The tests use **JUnit 5 (Jupiter)**. Add the JUnit 5 jars to your classpath and run via your IDE, or with the JUnit Platform Console Launcher:

```bash
java -jar junit-platform-console-standalone.jar -cp out --scan-classpath
```

---

## 💸 Fine Policy

| Rule          | Default value      |
|---------------|--------------------|
| Grace period  | 7 days from issue  |
| Fine rate     | ₹5.00 per overdue day |

Configurable via overloads in [`util/FineCalculator.java`](LibraryManagement/util/FineCalculator.java).

---

## 📝 Notes

- Compiled `*.class` files and serialized `*.dat` data files are intentionally excluded from version control (see [`.gitignore`](.gitignore)). The `.dat` files are generated on first run.
- This is an educational project; the encryption/hashing utilities are for learning purposes and not intended for production security.

---

## 👤 Author

**Sanjith** — [@Sanjith72](https://github.com/Sanjith72)
