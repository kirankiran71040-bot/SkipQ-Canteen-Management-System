package com.canteen.counter;

import com.canteen.exception.ItemSoldOutException;
import com.canteen.menu.ComboStock;
import com.canteen.order.StudentOrder;

public class OrderCounter {
    private final ComboStock stock;
    private final StudentOrder[] queue;
    private int front;
    private int rear;
    private int count;
    private boolean acceptingOrders = true;

    public OrderCounter(ComboStock stock, int capacity) {
        if (stock == null) {
            throw new IllegalArgumentException("Stock cannot be null.");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Queue capacity must be positive.");
        }
        this.stock = stock;
        this.queue = new StudentOrder[capacity];
    }

    public synchronized void submitOrder(StudentOrder order,
                                          int counterIndex, int itemIndex)
            throws InterruptedException, ItemSoldOutException {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null.");
        }

        while (count == queue.length && acceptingOrders) {
            wait();
        }
        if (!acceptingOrders) {
            throw new IllegalStateException("The counter is closed.");
        }

        int available = stock.getStock(counterIndex, itemIndex);
        if (available < order.getQuantity()) {
            throw new ItemSoldOutException("Not enough stock for "
                    + order.getItem().getName());
        }

        stock.setStock(counterIndex, itemIndex,
                available - order.getQuantity());

        queue[rear] = order;
        rear = (rear + 1) % queue.length;
        count++;
        notifyAll();
    }

    public synchronized StudentOrder takeNextOrder() throws InterruptedException {
        while (count == 0 && acceptingOrders) {
            wait();
        }
        if (count == 0) {
            return null;
        }

        StudentOrder next = queue[front];
        queue[front] = null;
        front = (front + 1) % queue.length;
        count--;
        notifyAll();
        return next;
    }

    public synchronized void finishOrders() {
        acceptingOrders = false;
        notifyAll();
    }

    public synchronized int getQueueSize() {
        return count;
    }
}
