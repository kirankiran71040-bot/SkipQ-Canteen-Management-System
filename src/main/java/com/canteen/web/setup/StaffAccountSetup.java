package com.canteen.web.setup;

import com.canteen.web.repository.DatabaseManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.Console;
import java.sql.*;
import java.util.Arrays;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

public class StaffAccountSetup {

    public static void main(String[] args) throws Exception {

        Console console = System.console();

        if (console == null) {
            System.out.println(
                "Run this utility from a supported terminal."
            );
            return;
        }

        System.out.println("============================");
        System.out.println("   SkipQ Staff Account Setup");
        System.out.println("============================");

        String role = console.readLine(
            "Enter role (CHEF or ADMIN): "
        ).trim().toUpperCase(Locale.ROOT);

        if (!role.equals("CHEF") &&
            !role.equals("ADMIN")) {

            System.out.println("Invalid staff role.");
            return;
        }

        String name = console.readLine(
            "Enter staff name: "
        ).trim();

        String email = console.readLine(
            "Enter email: "
        ).trim().toLowerCase(Locale.ROOT);

        char[] password = console.readPassword(
            "Enter password: "
        );

        char[] confirm = console.readPassword(
            "Confirm password: "
        );

        try {

            if (name.isBlank() ||
                name.length() > 100 ||
                email.length() > 254 ||
                !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") ||
                password == null ||
                password.length < 12 ||
                new String(password).getBytes(
                    StandardCharsets.UTF_8
                ).length > 72 ||
                !Arrays.equals(password, confirm)) {

                System.out.println(
                    "Invalid details or passwords do not match."
                );

                return;
            }

            String hash = new BCryptPasswordEncoder()
                .encode(new String(password));

            DatabaseManager database =
                new DatabaseManager();

            try (Connection c = database.connect();
                 PreparedStatement p = c.prepareStatement("""
                    INSERT INTO users
                    (name, email, password_hash, role)
                    VALUES (?, ?, ?, ?)
                    """)) {

                p.setString(1, name);
                p.setString(2, email);
                p.setString(3, hash);
                p.setString(4, role);

                p.executeUpdate();

                System.out.println(
                    "Staff account created successfully."
                );

                System.out.println("Name: " + name);
                System.out.println("Email: " + email);
                System.out.println("Role: " + role);

            } catch (SQLException e) {

                if (e.getErrorCode() == 19) {
                    System.out.println(
                        "Account already exists or details are invalid."
                    );
                } else {
                    throw e;
                }
            }

        } finally {

            if (password != null) {
                Arrays.fill(password, '\0');
            }

            if (confirm != null) {
                Arrays.fill(confirm, '\0');
            }
        }
    }
}
