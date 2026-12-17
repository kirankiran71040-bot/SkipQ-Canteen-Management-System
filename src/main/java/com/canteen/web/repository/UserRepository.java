package com.canteen.web.repository;

import java.sql.*;
import java.util.Locale;
import org.springframework.stereotype.Repository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Repository
public class UserRepository {

    private final DatabaseManager database;

    private final BCryptPasswordEncoder encoder =
        new BCryptPasswordEncoder();

    public UserRepository(DatabaseManager database) {
        this.database = database;
    }

    public record Account(
        int id,
        String name,
        String email,
        String passwordHash,
        String role
    ) {}

    public Account findByEmail(String email)
            throws SQLException {

        try (Connection c = database.connect();
             PreparedStatement p = c.prepareStatement("""
                SELECT id, name, email, password_hash, role
                FROM users WHERE email = ?
                """)) {

            p.setString(1,
                email.trim().toLowerCase(Locale.ROOT));

            try (ResultSet r = p.executeQuery()) {

                if (!r.next()) {
                    return null;
                }

                return new Account(
                    r.getInt("id"),
                    r.getString("name"),
                    r.getString("email"),
                    r.getString("password_hash"),
                    r.getString("role")
                );
            }
        }
    }

    public int registerStudent(
        String name, String email, String password
    ) throws SQLException {

        if (name == null || name.isBlank() ||
            name.length() > 100 ||
            email == null || email.length() > 254 ||
            !email.trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") ||
            password == null || password.length() < 8 ||
            password.getBytes(
                java.nio.charset.StandardCharsets.UTF_8
            ).length > 72) {

            throw new IllegalArgumentException(
                "Enter valid registration details."
            );
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        String hash = encoder.encode(password);

        try (Connection c = database.connect()) {

            c.setAutoCommit(false);

            try {

                try (PreparedStatement p = c.prepareStatement("""
                    INSERT INTO users
                    (name, email, password_hash, role)
                    VALUES (?, ?, ?, 'STUDENT')
                    """)) {

                    p.setString(1, name.trim());
                    p.setString(2, email);
                    p.setString(3, hash);

                    p.executeUpdate();
                }

                int id;

                try (Statement s = c.createStatement();
                     ResultSet r = s.executeQuery(
                         "SELECT last_insert_rowid()")) {

                    if (!r.next()) {
                        throw new SQLException(
                            "Unable to create account."
                        );
                    }

                    id = r.getInt(1);
                }

                try (PreparedStatement p = c.prepareStatement("""
                    INSERT INTO wallets
                    (user_id, balance_paise)
                    VALUES (?, 50000)
                    """)) {

                    p.setInt(1, id);
                    p.executeUpdate();
                }

                c.commit();

                return id;

            } catch (SQLException e) {

                c.rollback();
                throw e;
            }
        }
    }
}
