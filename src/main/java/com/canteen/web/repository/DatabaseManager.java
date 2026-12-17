package com.canteen.web.repository;

import java.sql.*;
import java.nio.file.*;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

@Component
public class DatabaseManager {

    private static final String DB_URL =
        "jdbc:sqlite:data/skipq.db";

    public Connection connect() throws SQLException {

        Connection connection =
            DriverManager.getConnection(DB_URL);

        try (Statement statement =
                 connection.createStatement()) {

            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");

        } catch (SQLException e) {
            connection.close();
            throw e;
        }

        return connection;
    }

    @PostConstruct
    public void initialize() throws Exception {

        Files.createDirectories(Path.of("data"));

        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {

            statement.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    email TEXT UNIQUE NOT NULL,
                    password_hash TEXT NOT NULL,
                    role TEXT NOT NULL
                        CHECK(role IN ('STUDENT','CHEF','ADMIN'))
                )
                """);

            statement.execute("""
                CREATE TABLE IF NOT EXISTS menu_items (
                    id INTEGER PRIMARY KEY,
                    name TEXT UNIQUE NOT NULL,
                    price_paise INTEGER NOT NULL
                        CHECK(price_paise >= 0),
                    stock INTEGER NOT NULL
                        CHECK(stock >= 0),
                    prep_time INTEGER NOT NULL,
                    category TEXT NOT NULL
                )
                """);

            statement.execute("""
                CREATE TABLE IF NOT EXISTS wallets (
                    user_id INTEGER PRIMARY KEY,
                    balance_paise INTEGER NOT NULL
                        CHECK(balance_paise >= 0),
                    FOREIGN KEY(user_id) REFERENCES users(id)
                )
                """);

            statement.execute("""
                CREATE TABLE IF NOT EXISTS orders (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    item_id INTEGER NOT NULL,
                    quantity INTEGER NOT NULL
                        CHECK(quantity > 0),
                    spice_level TEXT NOT NULL,
                    total_paise INTEGER NOT NULL
                        CHECK(total_paise >= 0),
                    status TEXT NOT NULL
                        CHECK(status IN (
                            'PLACED',
                            'COOKING',
                            'READY_FOR_PICKUP'
                        )),
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY(user_id) REFERENCES users(id),
                    FOREIGN KEY(item_id) REFERENCES menu_items(id)
                )
                """);

            statement.execute("""
                CREATE TABLE IF NOT EXISTS transactions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    order_id INTEGER,
                    amount_paise INTEGER NOT NULL,
                    type TEXT NOT NULL,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY(user_id) REFERENCES users(id),
                    FOREIGN KEY(order_id) REFERENCES orders(id)
                )
                """);

            System.out.println(
                "SkipQ SQLite database initialized successfully."
            );
        }
    }
}
