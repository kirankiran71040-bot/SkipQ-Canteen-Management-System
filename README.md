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

## Running the Application

Open a terminal inside the project directory.

Run:

    mvn clean test

Start the application:

    mvn spring-boot:run

Open the browser:

    http://localhost:8080

Students can register through:

    http://localhost:8080/register.html

Chef and administrator accounts require separate
authorized provisioning.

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
