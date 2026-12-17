package com.canteen.threads;





import com.canteen.counter.OrderCounter;
import com.canteen.exception.ItemSoldOutException;
import com.canteen.order.StudentOrder;

public class StudentOrderThread extends Thread {
    private final StudentOrder order;
    private final OrderCounter counter;
    private final int counterIndex;
    private final int itemIndex;

    public StudentOrderThread(String threadName, StudentOrder order,
                              OrderCounter counter, int counterIndex,
                              int itemIndex) {
        super(threadName);
        this.order = order;
        this.counter = counter;
        this.counterIndex = counterIndex;
        this.itemIndex = itemIndex;
    }

    @Override
    public void run() {
        try {
            counter.submitOrder(order, counterIndex, itemIndex);
            System.out.println(getName() + " placed the order.");
        } catch (ItemSoldOutException exception) {
            System.out.println(getName() + ": " + exception.getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            System.out.println(getName() + " was interrupted.");
        }
    }
}
