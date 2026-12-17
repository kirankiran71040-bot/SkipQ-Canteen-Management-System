package com.canteen.web.repository;

import java.sql.*;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Repository;

@Repository
public class CanteenRepository {

    private final DatabaseManager database;

    public CanteenRepository(DatabaseManager database) {
        this.database = database;
    }

    @PostConstruct
    public void initializeData() throws SQLException {

        try (Connection connection = database.connect()) {

            connection.setAutoCommit(false);

            try (Statement statement = connection.createStatement()) {

                statement.executeUpdate("""
                    INSERT OR IGNORE INTO users
                    (id, name, email, password_hash, role)
                    VALUES
                    (1, 'Demo Student', 'demo@skipq.invalid',
                    'LOGIN_DISABLED', 'STUDENT')
                    """);

                statement.executeUpdate("""
                    INSERT OR IGNORE INTO wallets
                    (user_id, balance_paise)
                    VALUES (1, 50000)
                    """);

                statement.executeUpdate("""
                    INSERT OR IGNORE INTO menu_items
                    (id, name, price_paise, stock,
                    prep_time, category)
                    VALUES
                    (1, 'Masala Dosa', 5000, 10, 8, 'Snack'),
                    (2, 'Idli', 3000, 10, 5, 'Snack'),
                    (3, 'Dosa Combo', 9000, 10, 15, 'Combo')
                    """);

                connection.commit();

                System.out.println(
                    "SkipQ initial database records are ready."
                );

            } catch (SQLException e) {

                connection.rollback();
                throw e;
            }
        }
    }
}
