package com.canteen;

import com.canteen.counter.OrderCounter;
import com.canteen.exception.LowWalletBalanceException;
import com.canteen.menu.ComboStock;
import com.canteen.menu.MenuManager;
import com.canteen.menu.SnackCombo;
import com.canteen.menu.SnackItem;
import com.canteen.order.StudentOrder;
import com.canteen.threads.ChefThread;
import com.canteen.threads.StudentOrderThread;

public class Main {
    public static void main(String[] args) {
        try {
            MenuManager menu = new MenuManager();
            menu.addItem(new SnackItem("Masala Dosa", 50.0, 8));
            menu.addItem(new SnackItem("Idli", 30.0, 5));
            menu.addItem(new SnackCombo("Dosa Combo", 90.0, 10, 3));

            menu.displayMenu();
            MenuManager.MenuSummary summary = menu.new MenuSummary();
            summary.displaySummary();

            ComboStock stock = new ComboStock(1, menu.getItemCount());
            stock.setStock(0, 0, 10);
            stock.setStock(0, 1, 10);
            stock.setStock(0, 2, 10);

            OrderCounter counter = new OrderCounter(stock, 2);

            StudentOrder order1 =
                    new StudentOrder("Masala Dosa:2:Medium", 200, menu);
            StudentOrder order2 =
                    new StudentOrder("Idli:1:Low", 100, menu);
            StudentOrder order3 =
                    new StudentOrder("Dosa Combo:3:Medium", 500, menu);

            StudentOrderThread student1 = new StudentOrderThread(
                    "Student-1", order1, counter, 0,
                    menu.getItemIndex("Masala Dosa"));
            StudentOrderThread student2 = new StudentOrderThread(
                    "Student-2", order2, counter, 0,
                    menu.getItemIndex("Idli"));
            StudentOrderThread student3 = new StudentOrderThread(
                    "Student-3", order3, counter, 0,
                    menu.getItemIndex("Dosa Combo"));

            ChefThread chef = new ChefThread(counter);
            chef.start();

            student1.start();
            student2.start();
            student3.start();

            // join() waits until all student threads finish submitting.
            student1.join();
            student2.join();
            student3.join();

            counter.finishOrders();
            chef.join();

            System.out.println("\n----- FINAL ORDERS -----");
            order1.displayOrder();
            order2.displayOrder();
            order3.displayOrder();

            System.out.println("Remaining Masala Dosa stock: "
                    + stock.getStock(0, menu.getItemIndex("Masala Dosa")));
            System.out.println("Remaining Idli stock: "
                    + stock.getStock(0, menu.getItemIndex("Idli")));
            System.out.println("Remaining Dosa Combo stock: "
                    + stock.getStock(0, menu.getItemIndex("Dosa Combo")));

        } catch (LowWalletBalanceException exception) {
            System.out.println("Payment error: " + exception.getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            System.out.println("Main thread was interrupted.");
        } catch (Exception exception) {
            System.out.println("Error: " + exception.getMessage());
        }
    }
}
