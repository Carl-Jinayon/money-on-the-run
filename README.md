<div align="center">

# 💸 Money on the Run
### Student Budget System

*A desktop application that helps students track daily expenses, set savings goals, and take control of their finances.*

[![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/17/)
[![NetBeans](https://img.shields.io/badge/IDE-NetBeans-1B6AC6?style=for-the-badge&logo=apache-netbeans-ide&logoColor=white)](https://netbeans.apache.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=for-the-badge&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Neon-336791?style=for-the-badge&logo=postgresql&logoColor=white)](https://neon.tech/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=for-the-badge)](LICENSE)

</div>

---

## 📖 Table of Contents

- [About the Project](#-about-the-project)
- [Key Features](#-key-features)
- [Architecture Overview](#-architecture-overview)
- [Database Schema](#-database-schema)
- [Prerequisites](#-prerequisites)
- [Getting Started](#-getting-started)
  - [Option A — Run the Pre-built JAR](#option-a--run-the-pre-built-jar)
  - [Option B — Build from Source (NetBeans)](#option-b--build-from-source-netbeans)
- [Database Setup](#-database-setup)
- [Project Structure](#-project-structure)
- [Dependencies](#-dependencies)
- [Contributing](#-contributing)
- [License](#-license)

---

## 🎯 About the Project

**Money on the Run** is a Java Swing desktop application developed as a Software Engineering final project. It is designed specifically for students who want a simple yet powerful way to:

- Record **daily allowance and spending** across multiple expense categories
- Monitor their **spending patterns** over time with detailed historical reports
- Set and track **personal savings goals** with progress tracking
- Manage their **account securely** with BCrypt-hashed passwords and recovery codes

The application supports **two database backends** out of the box — a local **MySQL** installation and a cloud **Neon (PostgreSQL)** database — making it easy to use whether you're offline or need your data accessible anywhere.

---

## ✨ Key Features

| Feature | Description |
|---|---|
| 🔐 **Secure Authentication** | BCrypt-hashed passwords, session tokens with expiry, single-instance lock |
| 📝 **Daily Expense Reports** | Log 10+ spending categories per day; editable within the last 7 days |
| 📊 **Report History and Analytics** | Browse full spending history; view Needs / Wants / Savings breakdowns |
| 🎯 **Savings Goal Tracking** | Set a named goal with a target amount and deadline; monitor progress daily |
| 📈 **Goal History** | Review past completed or cancelled goals |
| 📉 **Goal Variance Analysis** | Compare actual savings against your goal timeline |
| 🧾 **Report Export** | Generate printable/exportable summaries |
| 🧙 **DB Setup Wizard** | First-run GUI wizard to configure MySQL or Neon PostgreSQL |
| 👤 **Profile Management** | Update display name, first/last name, gender, profile picture |
| 🔑 **Account Recovery** | Reset password using a personal recovery code (BCrypt-hashed) |
| ❓ **In-app Help** | Comprehensive built-in help and FAQ panel |

---

## 🏗️ Architecture Overview

```
Student_Budget_System/
│
├── src/
│   ├── Default/                   # UI layer (Java Swing forms)
│   │   ├── default_frame          # Login / Registration screen
│   │   ├── user_frame             # Main dashboard (post-login)
│   │   ├── CreateReportFrame      # Daily expense report entry
│   │   ├── ReportDetailFrame      # View/edit a past report
│   │   ├── SetGoalFrame           # Create a new savings goal
│   │   ├── GoalHistoryFrame       # List of past goals
│   │   ├── GoalVarianceFrame      # Goal vs. actual savings chart
│   │   ├── HelpFrame              # In-app help and FAQ
│   │   ├── DatabaseSetupWizard    # First-run DB configuration
│   │   ├── changeCode             # Change recovery code UI
│   │   ├── changeUsername         # Change username UI
│   │   ├── password_reset         # Password reset UI
│   │   └── user_about             # About / profile page
│   │
│   └── user_defined_classes/      # Business logic and data layer
│       ├── main.java              # Application entry point
│       ├── DatabaseConfig.java    # JDBC connection factory (MySQL/PostgreSQL)
│       ├── SessionManager.java    # Session token management
│       ├── SessionInfo.java       # Session data value object
│       ├── CreateAccount.java     # Registration with full validation
│       ├── SignIn.java            # Login logic
│       ├── ResetPassword.java     # Password reset logic
│       ├── GoalManager.java       # CRUD for savings goals
│       ├── ReportHistoryManager.java  # Expense report queries and aggregation
│       ├── ReportStatusChecker.java   # Report state/eligibility checks
│       ├── ReportTableModel.java  # Swing table model for reports
│       ├── UserProfileManager.java    # Profile read/write operations
│       ├── ChangeUsername.java    # Username change business logic
│       └── ChangeRecoveryCode.java    # Recovery code change logic
│
├── src/resources/                 # Images and icons used in the UI
├── src/jarFiles/                  # Bundled third-party JAR libraries
├── src/money_on_the_run.sql       # MySQL database schema
├── dist/Student_Budget_System.jar # Pre-built runnable JAR
├── db.properties.example          # Template for database credentials
└── run.bat                        # Windows quick-launch script
```

**Design Pattern:** The project follows a lightweight **layered architecture** — the `Default` package handles all Swing UI concerns while `user_defined_classes` encapsulates data access and business logic, keeping them cleanly separated.

---

## 🗄️ Database Schema

The application uses **three tables**:

```sql
users
 ├── user_id          BIGINT PK AUTO_INCREMENT
 ├── username         VARCHAR(30) UNIQUE NOT NULL
 ├── password_hash    VARCHAR(255)       -- BCrypt
 ├── display_name     VARCHAR(100)
 ├── first_name / last_name / gender / birthday
 ├── reset_code_hash  VARCHAR(255)       -- BCrypt
 ├── session_token    VARCHAR(255)
 ├── session_expiry   DATETIME
 ├── profile_image    LONGBLOB
 └── is_deleted       TINYINT(1)

expense_reports
 ├── report_id        INT PK AUTO_INCREMENT
 ├── user_id          BIGINT FK → users
 ├── current_date_stamp DATE
 ├── allowance        DOUBLE
 ├── essential / food / transportation / healthcare  -- "Needs"
 ├── cravings / personal_care / shoppings            -- "Wants"
 ├── emergency / goals / debt_paydown                -- "Savings"
 ├── others / unallocated_money
 └── is_deleted       TINYINT(1)

user_goals
 ├── goal_id          INT PK AUTO_INCREMENT
 ├── user_id          BIGINT FK → users
 ├── goal_name        VARCHAR(100)
 ├── target_amount    DECIMAL(10,2)
 ├── start_date / end_date  DATE
 ├── status           ENUM('active','completed','cancelled')
 └── is_deleted       TINYINT(1)
```

Import the schema from [`src/money_on_the_run.sql`](src/money_on_the_run.sql).

---

## 📋 Prerequisites

| Requirement | Version | Notes |
|---|---|---|
| Java (JDK / JRE) | **17+** | [Download OpenJDK 17](https://adoptium.net/) |
| Database | MySQL 8+ **or** Neon PostgreSQL | Choose one |
| NetBeans IDE *(build only)* | 17+ | Only needed to build from source |

> **Quick check:** Run `java -version` in your terminal. You need at least `17`.

---

## 🚀 Getting Started

### Option A — Run the Pre-built JAR

This is the fastest way to get up and running.

**Step 1 — Set up the database**

See [Database Setup](#-database-setup) below.

**Step 2 — Copy and configure credentials**

```bash
cp db.properties.example db.properties
# Edit db.properties with your database details
```

Place `db.properties` in the **same folder as the JAR** (`dist/`).

**Step 3 — Launch the application**

```bash
# Linux / macOS
java -jar dist/Student_Budget_System.jar

# Windows (double-click or run)
run.bat
```

> If `db.properties` is missing, a **Database Setup Wizard** will appear on first launch to guide you through configuration.

---

### Option B — Build from Source (NetBeans)

**Step 1 — Clone the repository**

```bash
git clone https://github.com/Carl-Jinayon/money-on-the-run.git
cd money-on-the-run
```

**Step 2 — Open in NetBeans**

1. Launch **Apache NetBeans 17+**
2. Go to **File → Open Project**
3. Navigate to the cloned folder and select `Student_Budget_System`
4. Click **Open Project**

**Step 3 — Resolve libraries**

All required JARs are already included in `src/jarFiles/`. NetBeans will pick them up automatically via the `project.properties` classpath.

**Step 4 — Configure the database**

Copy and edit `db.properties.example` as described in [Database Setup](#-database-setup).

**Step 5 — Build and run**

Press **F6** (Run Project) or use **Run → Run Project** from the menu.

---

## 🛠️ Database Setup

### MySQL (Local)

```sql
-- 1. Create the database
CREATE DATABASE money_on_the_run CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

-- 2. Import the schema
-- mysql -u root -p money_on_the_run < src/money_on_the_run.sql
```

Then set `db.properties`:

```properties
db.type=mysql
db.host=localhost
db.port=3306
db.name=money_on_the_run
db.user=root
db.password=your_password
db.sslmode=
db.channel_binding=
```

---

### Neon PostgreSQL (Cloud — Recommended for Portability)

1. Create a free project at [neon.tech](https://neon.tech/)
2. In the Neon SQL editor, paste and run the contents of `src/money_on_the_run.sql`
3. Copy your connection string details into `db.properties`:

```properties
db.type=postgresql
db.host=ep-xxxx.us-east-2.aws.neon.tech
db.port=5432
db.name=money_on_the_run
db.user=your_neon_user
db.password=your_neon_password
db.sslmode=require
db.channel_binding=disable
```

> ⚠️ **Security reminder:** `db.properties` is listed in `.gitignore`. Never commit real credentials to version control. Use `db.properties.example` as the committed template.

---

## 📁 Project Structure

```
Student_Budget_System/
├── src/
│   ├── Default/                   # Swing UI forms (.java + .form)
│   ├── user_defined_classes/      # Business logic and DAO layer
│   ├── resources/                 # PNG/JPG icons and images
│   ├── jarFiles/                  # Bundled dependency JARs
│   └── money_on_the_run.sql       # Database creation script
├── build/                         # Compiled .class files (auto-generated)
├── dist/
│   ├── Student_Budget_System.jar  # Runnable application JAR
│   └── lib/                       # Runtime dependency JARs (auto-copied)
├── nbproject/                     # NetBeans project configuration
├── test/                          # Unit test sources
├── .gitignore
├── db.properties.example          # Copy to db.properties and fill in
├── LICENSE
├── README.md
└── run.bat                        # Windows launch script
```

---

## 📦 Dependencies

| Library | Version | Purpose |
|---|---|---|
| [jBCrypt](https://www.mindrot.org/projects/jBCrypt/) | 0.4 | Password and recovery code hashing |
| [JCalendar](https://toedter.com/jcalendar/) | 1.4 | Date picker component |
| [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) | 9.6.0 | MySQL JDBC driver |
| [PostgreSQL JDBC](https://jdbc.postgresql.org/) | 42.7.11 | PostgreSQL JDBC driver |

All JARs are bundled in `src/jarFiles/` — no separate installation is required.

---

## 🤝 Contributing

Contributions, bug reports, and feature suggestions are welcome!

1. **Fork** the repository
2. Create a new branch: `git checkout -b feature/your-feature-name`
3. Make your changes and commit: `git commit -m "feat: add your feature"`
4. Push to your fork: `git push origin feature/your-feature-name`
5. Open a **Pull Request** against `main`

Please make sure to:
- Follow the existing code style
- Not commit `db.properties` (real credentials)
- Test your changes against both MySQL and PostgreSQL if modifying database logic

---

## 📄 License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

---

<div align="center">
Made with ❤️ by the <b>Money on the Run</b> Team &nbsp;·&nbsp; Software Engineering Final Project &nbsp;·&nbsp; 2026
</div>
