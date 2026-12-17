package com.canteen.menu;

public abstract class MenuItem {
    private final String name;
    private final double price;

    public MenuItem(String name, double price) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Item name cannot be empty.");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative.");
        }
        this.name = name.trim();
        this.price = price;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    public abstract int getPrepTime();

    public void displayDetails() {
        System.out.println(name + " | Rs. " + price
                + " | Preparation: " + getPrepTime() + " minutes");
    }
}
