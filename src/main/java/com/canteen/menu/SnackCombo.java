package com.canteen.menu;

import com.canteen.order.Payable;

public class SnackCombo extends SnackItem implements Payable {
    private final int itemsIncluded;

    public SnackCombo(String name, double price, int prepTime, int itemsIncluded) {
        super(name, price, prepTime);
        if (itemsIncluded <= 0) {
            throw new IllegalArgumentException("A combo must include at least one item.");
        }
        this.itemsIncluded = itemsIncluded;
    }

    @Override
    public int getPrepTime() {
        return super.getPrepTime() + 5;
    }

    @Override
    public double calculatePayment(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        double total = getPrice() * quantity;
        if (quantity >= 3) {





            total = total * 0.95; // 5% discount for orders of 3 or more combos
        }
        return total;
    }

    public int getItemsIncluded() {
        return itemsIncluded;
    }

    @Override
    public void displayDetails() {
        super.displayDetails();
        System.out.println("Items included in combo: " + itemsIncluded);
    }
}
