package com.canteen.threads;

import com.canteen.counter.OrderCounter;
import com.canteen.order.OrderStatus;
import com.canteen.order.StudentOrder;

public class ChefThread extends Thread {
    private final OrderCounter counter;

    public ChefThread(OrderCounter counter) {
        super("Chef");
        this.counter = counter;
    }

    @Override
    public void run() {
        try {
            while (true) {
                StudentOrder order = counter.takeNextOrder();
                if (order == null) {
                    break;
                }

                order.setStatus(OrderStatus.COOKING);
                System.out.println("Chef is preparing: " + order.getItem().getName());
                Thread.sleep(1000);

                order.setStatus(OrderStatus.READY_FOR_PICKUP);
                System.out.println("Order ready: " + order.getItem().getName());
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            System.out.println("Chef thread was interrupted.");
        }
    }
}
