package com.canteen.menu;

public class SnackItem extends MenuItem {
    private final int prepTime;

    public SnackItem(String name, double price, int prepTime) {
        super(name, price);
        if (prepTime < 0) {
            throw new IllegalArgumentException("Preparation time cannot be negative.");
        }
        this.prepTime = prepTime;
    }

    @Override
    public int getPrepTime() {
        return prepTime;
    }
}
