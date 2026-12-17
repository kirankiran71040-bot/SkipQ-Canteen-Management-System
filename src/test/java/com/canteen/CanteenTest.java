package com.canteen;

import com.canteen.counter.OrderCounter;
import com.canteen.exception.ItemSoldOutException;
import com.canteen.exception.LowWalletBalanceException;
import com.canteen.menu.ComboStock;
import com.canteen.menu.MenuManager;
import com.canteen.menu.SnackCombo;
import com.canteen.menu.SnackItem;
import com.canteen.order.OrderStatus;
import com.canteen.order.StudentOrder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CanteenTest {





    private MenuManager createMenu() {
        MenuManager menu = new MenuManager();
        menu.addItem(new SnackItem("Idli", 30.0, 5));
        menu.addItem(new SnackCombo("Dosa Combo", 90.0, 10, 3));
        return menu;
    }

    @Test
    void validOrderIsCreated() throws Exception {
        StudentOrder order = new StudentOrder(
                "Idli:2:Low", 100.0, createMenu());
        assertEquals(2, order.getQuantity());
        assertEquals(60.0, order.getTotalAmount(), 0.001);
        assertEquals(OrderStatus.PLACED, order.getStatus());
    }

    @Test
    void invalidQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new StudentOrder("Idli:0:Low", 100.0, createMenu()));
    }

    @Test
    void lowWalletBalanceIsRejected() {
        assertThrows(LowWalletBalanceException.class,
                () -> new StudentOrder("Idli:2:Low", 40.0, createMenu()));
    }

    @Test
    void invalidInputFormatIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new StudentOrder("Idli-2-Low", 100.0, createMenu()));
    }

    @Test
    void comboUsesPayableCalculation() throws Exception {
        StudentOrder order = new StudentOrder(
                "Dosa Combo:3:Medium", 300.0, createMenu());
        assertEquals(256.5, order.getTotalAmount(), 0.001);
    }

    @Test
    void stockIsReducedWhenOrderIsSubmitted() throws Exception {
        MenuManager menu = createMenu();
        StudentOrder order = new StudentOrder("Idli:2:Low", 100.0, menu);
        ComboStock stock = new ComboStock(1, menu.getItemCount());
        stock.setStock(0, menu.getItemIndex("Idli"), 5);

        OrderCounter counter = new OrderCounter(stock, 3);
        counter.submitOrder(order, 0, menu.getItemIndex("Idli"));

        assertEquals(3, stock.getStock(0, menu.getItemIndex("Idli")));
        assertEquals(1, counter.getQueueSize());
    }

    @Test
    void soldOutItemThrowsCustomException() throws Exception {
        MenuManager menu = createMenu();
        StudentOrder order = new StudentOrder("Idli:2:Low", 100.0, menu);
        ComboStock stock = new ComboStock(1, menu.getItemCount());
        stock.setStock(0, menu.getItemIndex("Idli"), 1);

        OrderCounter counter = new OrderCounter(stock, 3);
        assertThrows(ItemSoldOutException.class,
                () -> counter.submitOrder(order, 0, menu.getItemIndex("Idli")));
    }

    @Test
    void recursiveDiscountIsCalculated() {
        ComboStock stock = new ComboStock(1, 1);
        assertEquals(18.0, stock.calculateComboDiscount(90.0, 3), 0.001);
    }
}
