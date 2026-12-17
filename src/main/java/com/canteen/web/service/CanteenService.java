package com.canteen.web.service;

import com.canteen.menu.*;
import com.canteen.order.*;
import com.canteen.counter.OrderCounter;
import com.canteen.web.repository.OrderPersistence;
import com.canteen.web.repository.CanteenRepository;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import java.util.*;

@Service
public class CanteenService {

    private final OrderPersistence persistence;
    private final MenuManager menu = new MenuManager();

    private ComboStock stock;
    private OrderCounter counter;

    private final Map<Integer, StudentOrder> orders =
        new LinkedHashMap<>();

    private final Map<Integer, String> spices =
        new HashMap<>();

    private final Map<Integer, Integer> owners =
        new HashMap<>();

    private int nextOrderId = 1;
    private Integer activeOrderId;
    private boolean available = false;

    private final List<String> itemNames = List.of(
        "Masala Dosa", "Idli", "Dosa Combo"
    );

    public CanteenService(
            OrderPersistence persistence,
            CanteenRepository initialData) {

        this.persistence = persistence;

        menu.addItem(new SnackItem("Masala Dosa", 50.0, 8));
        menu.addItem(new SnackItem("Idli", 30.0, 5));
        menu.addItem(new SnackCombo("Dosa Combo", 90.0, 10, 3));
    }

    @PostConstruct
    public void initialize() throws Exception {

        restore();

        System.out.println(
            "SkipQ multi-user state restored successfully."
        );
    }

    private void restore() throws Exception {

        available = false;

        OrderPersistence.Snapshot saved = persistence.load();

        orders.clear();
        spices.clear();
        owners.clear();

        activeOrderId = null;
        nextOrderId = 1;

        stock = new ComboStock(1, menu.getItemCount());

        Map<Integer, Integer> temporaryStock =
            new HashMap<>(saved.stock());

        long pending = saved.orders().stream()
            .filter(o -> o.status().equals("PLACED"))
            .count();

        if (pending > 30) {
            throw new IllegalStateException(
                "Saved queue exceeds capacity."
            );
        }

        for (var row : saved.orders()) {

            if (row.status().equals("PLACED")) {

                temporaryStock.merge(
                    row.itemId(),
                    row.quantity(),
                    Integer::sum
                );
            }
        }

        for (int i = 0; i < menu.getItemCount(); i++) {

            if (!temporaryStock.containsKey(i + 1)) {
                throw new IllegalStateException(
                    "Saved inventory is missing."
                );
            }

            stock.setStock(
                0, i, temporaryStock.get(i + 1)
            );
        }

        counter = new OrderCounter(stock, 30);

        for (var row : saved.orders()) {

            String input = row.itemName() + ":" +
                row.quantity() + ":" + row.spiceLevel();

            StudentOrder order = new StudentOrder(
                input, Double.MAX_VALUE, menu
            );

            if (Math.round(order.getTotalAmount() * 100)
                    != row.totalPaise()) {

                throw new IllegalStateException(
                    "Saved order price does not match."
                );
            }

            OrderStatus status =
                OrderStatus.valueOf(row.status());

            switch (status) {

                case PLACED:
                    counter.submitOrder(
                        order, 0, row.itemId() - 1
                    );
                    break;

                case COOKING:

                    if (activeOrderId != null) {
                        throw new IllegalStateException(
                            "Multiple active cooking orders."
                        );
                    }

                    activeOrderId = row.id();
                    break;

                case READY_FOR_PICKUP:
                    break;
            }

            order.setStatus(status);

            orders.put(row.id(), order);
            spices.put(row.id(), row.spiceLevel());
            owners.put(row.id(), row.userId());

            nextOrderId = Math.max(
                nextOrderId, row.id() + 1
            );
        }

        available = true;
    }

    private void ensureAvailable() {

        if (!available) {
            throw new IllegalStateException(
                "Database state unavailable. Restart required."
            );
        }
    }

    private void recover(Exception original) {

        try {
            restore();
        } catch (Exception recoveryError) {

            available = false;
            original.addSuppressed(recoveryError);
        }
    }

    public synchronized List<Map<String, Object>> getMenu() {

        ensureAvailable();

        List<Map<String, Object>> result = new ArrayList<>();

        for (String name : itemNames) {

            MenuItem item = menu.findItem(name);
            int index = menu.getItemIndex(name);

            result.add(Map.of(
                "id", index + 1,
                "name", item.getName(),
                "price", item.getPrice(),
                "prepTime", item.getPrepTime(),
                "stock", stock.getStock(0, index),
                "category", item instanceof SnackCombo
                    ? "Combo" : "Snack"
            ));
        }

        return result;
    }

    public synchronized Map<String, Object> placeOrder(
            int userId,
            String itemName,
            int quantity,
            String spiceLevel) throws Exception {

        ensureAvailable();

        if (userId <= 0 ||
            itemName == null ||
            quantity <= 0 ||
            spiceLevel == null ||
            !List.of("LOW", "MEDIUM", "HIGH")
                .contains(spiceLevel)) {

            throw new IllegalArgumentException(
                "Invalid order input."
            );
        }

        MenuItem item = menu.findItem(itemName);

        if (item == null) {
            throw new IllegalArgumentException(
                "Item not found."
            );
        }

        double walletBalance =
            persistence.getBalance(userId) / 100.0;

        String input = item.getName() + ":" +
            quantity + ":" + spiceLevel;

        StudentOrder order = new StudentOrder(
            input, walletBalance, menu
        );

        int index = menu.getItemIndex(item.getName());

        if (counter.getQueueSize() >= 30) {
            throw new IllegalStateException(
                "Order queue is full."
            );
        }

        int id = nextOrderId;

        long totalPaise = Math.round(
            order.getTotalAmount() * 100
        );

        try {

            counter.submitOrder(order, 0, index);

            persistence.saveOrder(
                id, userId, index + 1,
                quantity, spiceLevel, totalPaise
            );

            orders.put(id, order);
            spices.put(id, spiceLevel);
            owners.put(id, userId);

            nextOrderId++;

            return orderDetails(id, order);

        } catch (Exception e) {

            recover(e);
            throw e;
        }
    }

    private Map<String, Object> orderDetails(
            int id, StudentOrder order) {

        return Map.of(
            "orderId", id,
            "itemName", order.getItem().getName(),
            "quantity", order.getQuantity(),
            "totalAmount", order.getTotalAmount(),
            "spiceLevel", spices.get(id),
            "status", order.getStatus().name()
        );
    }

    public synchronized List<Map<String, Object>> getOrders(
            int userId) {

        ensureAvailable();

        List<Map<String, Object>> result = new ArrayList<>();

        orders.forEach((id, order) -> {

            if (Objects.equals(owners.get(id), userId)) {
                result.add(orderDetails(id, order));
            }
        });

        return result;
    }

    public synchronized List<Map<String, Object>> getOrders() {

        ensureAvailable();

        List<Map<String, Object>> result = new ArrayList<>();

        orders.forEach((id, order) ->
            result.add(orderDetails(id, order))
        );

        return result;
    }

    public synchronized Map<String, Object> getWallet(
            int userId) throws Exception {

        ensureAvailable();

        return Map.of(
            "balance",
            persistence.getBalance(userId) / 100.0
        );
    }

    public synchronized Map<String, Object> startCooking()
            throws InterruptedException {

        ensureAvailable();

        if (activeOrderId != null) {
            throw new IllegalStateException(
                "Complete the current order first."
            );
        }

        if (counter.getQueueSize() == 0) {
            throw new IllegalStateException(
                "No pending orders."
            );
        }

        try {

            StudentOrder order = counter.takeNextOrder();

            for (var entry : orders.entrySet()) {

                if (entry.getValue() == order) {

                    int id = entry.getKey();

                    persistence.updateStatus(
                        id, "PLACED", "COOKING"
                    );

                    activeOrderId = id;
                    order.setStatus(OrderStatus.COOKING);

                    return orderDetails(id, order);
                }
            }

            throw new IllegalStateException(
                "Order not found."
            );

        } catch (InterruptedException e) {

            recover(e);
            Thread.currentThread().interrupt();
            throw e;

        } catch (Exception e) {

            recover(e);

            throw new IllegalStateException(
                "Unable to start cooking.", e
            );
        }
    }

    public synchronized Map<String, Object> markReady(int id) {

        ensureAvailable();

        StudentOrder order = orders.get(id);

        if (order == null) {
            throw new IllegalArgumentException(
                "Order not found."
            );
        }

        if (!Objects.equals(activeOrderId, id)) {
            throw new IllegalStateException(
                "This order is not currently cooking."
            );
        }

        try {

            persistence.updateStatus(
                id, "COOKING", "READY_FOR_PICKUP"
            );

            order.setStatus(
                OrderStatus.READY_FOR_PICKUP
            );

            activeOrderId = null;

            return orderDetails(id, order);

        } catch (Exception e) {

            recover(e);

            throw new IllegalStateException(
                "Unable to complete order.", e
            );
        }
    }

    public synchronized Map<String, Object> restock(
            int itemId, int quantity) throws Exception {

        ensureAvailable();

        if (itemId < 1 || itemId > menu.getItemCount()
                || quantity < 1 || quantity > 1000) {

            throw new IllegalArgumentException(
                "Invalid item or quantity."
            );
        }

        int index = itemId - 1;

        int newStock = stock.getStock(0, index) + quantity;

        try {

            persistence.restock(itemId, quantity);

            stock.setStock(0, index, newStock);

            return Map.of(
                "itemId", itemId,
                "stock", newStock
            );

        } catch (Exception e) {
            recover(e);
            throw e;
        }
    }
}
