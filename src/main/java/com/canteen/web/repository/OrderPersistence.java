package com.canteen.web.repository;

import java.sql.*;
import java.util.*;
import org.springframework.stereotype.Repository;

@Repository
public class OrderPersistence {

    private final DatabaseManager database;

    public OrderPersistence(DatabaseManager database) {
        this.database = database;
    }

    public record SavedOrder(
        int id,
        int userId,
        int itemId,
        String itemName,
        int quantity,
        String spiceLevel,
        long totalPaise,
        String status
    ) {}

    public record Snapshot(
        Map<Integer, Long> wallets,
        Map<Integer, Integer> stock,
        List<SavedOrder> orders
    ) {}

    public Snapshot load() throws SQLException {

        try (Connection c = database.connect()) {

            c.setAutoCommit(false);

            Map<Integer, Long> wallets = new LinkedHashMap<>();
            Map<Integer, Integer> stock = new LinkedHashMap<>();
            List<SavedOrder> orders = new ArrayList<>();

            try (Statement s = c.createStatement();
                 ResultSet r = s.executeQuery(
                    "SELECT user_id, balance_paise FROM wallets")) {

                while (r.next()) {
                    wallets.put(
                        r.getInt("user_id"),
                        r.getLong("balance_paise")
                    );
                }
            }

            try (Statement s = c.createStatement();
                 ResultSet r = s.executeQuery(
                    "SELECT id, stock FROM menu_items ORDER BY id")) {

                while (r.next()) {
                    stock.put(r.getInt("id"), r.getInt("stock"));
                }
            }

            try (Statement s = c.createStatement();
                 ResultSet r = s.executeQuery("""
                    SELECT o.*, m.name AS item_name
                    FROM orders o
                    JOIN menu_items m ON m.id = o.item_id
                    ORDER BY o.id
                    """)) {

                while (r.next()) {

                    orders.add(new SavedOrder(
                        r.getInt("id"),
                        r.getInt("user_id"),
                        r.getInt("item_id"),
                        r.getString("item_name"),
                        r.getInt("quantity"),
                        r.getString("spice_level"),
                        r.getLong("total_paise"),
                        r.getString("status")
                    ));
                }
            }

            c.commit();

            return new Snapshot(wallets, stock, orders);
        }
    }

    public long getBalance(int userId) throws SQLException {

        try (Connection c = database.connect();
             PreparedStatement p = c.prepareStatement(
                "SELECT balance_paise FROM wallets WHERE user_id = ?")) {

            p.setInt(1, userId);

            try (ResultSet r = p.executeQuery()) {

                if (!r.next()) {
                    throw new SQLException("Student wallet not found");
                }

                return r.getLong("balance_paise");
            }
        }
    }

    public void saveOrder(
        int id, int userId, int itemId, int quantity,
        String spice, long totalPaise
    ) throws SQLException {

        try (Connection c = database.connect()) {

            c.setAutoCommit(false);

            try {

                try (PreparedStatement p = c.prepareStatement("""
                    UPDATE menu_items
                    SET stock = stock - ?
                    WHERE id = ? AND stock >= ?
                    """)) {

                    p.setInt(1, quantity);
                    p.setInt(2, itemId);
                    p.setInt(3, quantity);

                    if (p.executeUpdate() != 1) {
                        throw new SQLException("Insufficient stock");
                    }
                }

                try (PreparedStatement p = c.prepareStatement("""
                    UPDATE wallets
                    SET balance_paise = balance_paise - ?
                    WHERE user_id = ? AND balance_paise >= ?
                    """)) {

                    p.setLong(1, totalPaise);
                    p.setInt(2, userId);
                    p.setLong(3, totalPaise);

                    if (p.executeUpdate() != 1) {
                        throw new SQLException("Insufficient balance");
                    }
                }

                try (PreparedStatement p = c.prepareStatement("""
                    INSERT INTO orders
                    (id, user_id, item_id, quantity,
                     spice_level, total_paise, status)
                    VALUES (?, ?, ?, ?, ?, ?, 'PLACED')
                    """)) {

                    p.setInt(1, id);
                    p.setInt(2, userId);
                    p.setInt(3, itemId);
                    p.setInt(4, quantity);
                    p.setString(5, spice);
                    p.setLong(6, totalPaise);

                    p.executeUpdate();
                }

                try (PreparedStatement p = c.prepareStatement("""
                    INSERT INTO transactions
                    (user_id, order_id, amount_paise, type)
                    VALUES (?, ?, ?, 'DEBIT')
                    """)) {

                    p.setInt(1, userId);
                    p.setInt(2, id);
                    p.setLong(3, totalPaise);

                    p.executeUpdate();
                }

                c.commit();

            } catch (SQLException e) {

                c.rollback();
                throw e;
            }
        }
    }

    public void updateStatus(
        int id, String oldStatus, String newStatus
    ) throws SQLException {

        try (Connection c = database.connect();
             PreparedStatement p = c.prepareStatement("""
                UPDATE orders SET status = ?
                WHERE id = ? AND status = ?
                """)) {

            p.setString(1, newStatus);
            p.setInt(2, id);
            p.setString(3, oldStatus);

            if (p.executeUpdate() != 1) {
                throw new SQLException("Invalid order status");
            }
        }
    }

    public void restock(int itemId, int quantity)
            throws SQLException {

        try (Connection c = database.connect();
             PreparedStatement p = c.prepareStatement("""
                UPDATE menu_items
                SET stock = stock + ?
                WHERE id = ? AND stock <= 1000000 - ?
                """)) {

            p.setInt(1, quantity);
            p.setInt(2, itemId);
            p.setInt(3, quantity);

            if (p.executeUpdate() != 1) {
                throw new SQLException("Unable to restock item.");
            }
        }
    }
}
