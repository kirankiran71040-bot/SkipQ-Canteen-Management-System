package com.canteen.menu;

public class ComboStock {
    private final int[][] stock;

    public ComboStock(int counters, int items) {
        if (counters <= 0 || items <= 0) {
            throw new IllegalArgumentException("Counters and items must be positive.");
        }
        stock = new int[counters][items];
    }

    public void setStock(int counter, int item, int quantity) {





        checkIndexes(counter, item);
        if (quantity < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
        stock[counter][item] = quantity;
    }

    public int getStock(int counter, int item) {
        checkIndexes(counter, item);
        return stock[counter][item];
    }

    private void checkIndexes(int counter, int item) {
        if (counter < 0 || counter >= stock.length
                || item < 0 || item >= stock[counter].length) {
            throw new IndexOutOfBoundsException("Invalid counter or menu item index.");
        }
    }

    // Recursion example: calculate a 10% discount on each combo after the first.
    public double calculateComboDiscount(double comboPrice, int quantity) {
        if (comboPrice < 0 || quantity < 0) {
            throw new IllegalArgumentException("Price and quantity cannot be negative.");
        }
        if (quantity <= 1) {
            return 0.0;
        }
        return (comboPrice * 0.10)
                + calculateComboDiscount(comboPrice, quantity - 1);
    }
}
