# SkipQ - Canteen Skip-the-Queue

## Project Overview

SkipQ is a web-based campus canteen management system
designed to reduce waiting time through food pre-ordering,
digital wallets and kitchen order management.

## Problem Statement

Students spend a significant portion of their college
break waiting in canteen queues. Manual ordering also
creates difficulties in inventory and order management.

## Proposed Solution

A centralized web application connecting students,
kitchen staff and canteen administrators.

## Features

### Student
- Account registration and login
- Food menu and pre-ordering
- Individual digital wallet
- Order status tracking
- Quantity and spice-level selection

### Chef
- View incoming orders
- Start food preparation
- Mark orders ready for pickup

### Administrator
- Revenue monitoring
- Inventory management and restocking
- Order analytics
- Transaction records
- CSV export

## Technology Stack

- Frontend: HTML, CSS, JavaScript
- Backend: Java and Spring Boot 4.0.0
- Security: Spring Security
- Database: SQLite
- Build Tool: Apache Maven
- Testing: JUnit

## Java Concepts

- Classes and Objects
- Encapsulation
- Abstraction
- Multilevel Inheritance
- Polymorphism
- Interfaces
- Arrays and Two-Dimensional Arrays
- Recursion
- Inner Classes
- Exception Handling
- Multithreading
- Synchronization
- Queue Management
- Packages

The original Java source includes console demonstration
features that are not all directly invoked by the website.

## System Requirements

- Java 21 recommended
- Apache Maven 3.9 or later
- Modern web browser
- Internet connection for initial Maven dependency download

## Running the Application (Local Demo)

### 1. Clone and start SkipQ

Install Java (JDK 21 recommended), Apache Maven 3.9+, and Git. Verify that `java -version` and `mvn -version` work in your terminal.

```sh
git clone https://github.com/kirankiran71040-bot/SkipQ-Canteen-Management-System.git
cd SkipQ-Canteen-Management-System
mvn clean test
mvn spring-boot:run
```

Keep this terminal running. When the application starts, open [http://localhost:8080](http://localhost:8080). SQLite creates its local database automatically in `data/skipq.db`.

### 2. Create a student account

Open [http://localhost:8080/register.html](http://localhost:8080/register.html), enter a name, email and a password (at least 8 characters), and register. Sign in using your new account. A new student receives a simulated ₹500 wallet balance.

### 3. Create chef and administrator accounts

With the server still running, open a **second terminal in the same project folder**. Staff accounts are created using the included local setup utility; public registration creates student accounts only.

**Windows (PowerShell):**

```powershell
mvn dependency:build-classpath "-Dmdep.outputFile=classpath.txt"
$cp = 'target\classes;' + (Get-Content .\classpath.txt -Raw).Trim()
java -cp $cp com.canteen.web.setup.StaffAccountSetup
```

**macOS/Linux (shell):**

```sh
mvn dependency:build-classpath -Dmdep.outputFile=classpath.txt
java -cp "target/classes:$(cat classpath.txt)" com.canteen.web.setup.StaffAccountSetup
```

When prompted, enter `CHEF`, a staff name, a unique email, and a password of at least 12 characters. Confirm the password. Password input is hidden. Run the Java command again and enter `ADMIN` with a different email and password.

### 4. Explore all three dashboards

Go to [http://localhost:8080/login](http://localhost:8080) and use the account you created. The application redirects automatically according to the account role:

- **Student:** `/` — browse food, place an order, and track progress.
- **Chef:** `/chef.html` — start the next waiting order and mark it ready.
- **Admin:** `/admin.html` — monitor orders, inventory, and recorded revenue.

Log out before switching accounts, or use separate browser profiles. For a complete demo, place a few student orders, update their status from the chef dashboard, and check admin analytics. No real payments are processed. The database is deliberately excluded from GitHub, so each local installation starts with its own data; no default staff credentials are provided. Keep the prototype and demo accounts local.

## Building the Executable JAR

    mvn clean package spring-boot:repackage

Run the generated JAR:

    java -jar target/canteen-skip-the-queue-1.0-SNAPSHOT.jar

## Original Source Code Integrity

All 15 original Java files were verified using SHA-256
checksums and remained unchanged during development.

The web application was implemented through additional
Java classes, frontend resources and Maven dependencies.

## Testing Results

- Original Java unit tests: 8 passed
- Compilation: Successful
- Database persistence: Verified
- Restocking persistence: Verified
- Student access restrictions: Verified
- Executable JAR: Tested

## Limitations

- Designed for local college demonstration.
- Digital wallet uses simulated funds.
- No real payment gateway integration.
- Production security auditing is pending.
- Existing demonstration database is excluded from
  the source-code submission.

## Conclusion

SkipQ demonstrates the practical application of
object-oriented Java programming in a full-stack
canteen management system.
