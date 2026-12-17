package com.canteen.menu;

public class MenuManager {
    private MenuItem[] items;
    private int count;

    public MenuManager() {
        items = new MenuItem[5];
        count = 0;
    }

    public void addItem(MenuItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Menu item cannot be null.");
        }
        if (count == items.length) {
            MenuItem[] larger = new MenuItem[items.length * 2];
            for (int i = 0; i < items.length; i++) {
                 larger[i] = items[i];
            }
            items = larger;
        }
        items[count] = item;
        count++;
    }

    public void displayMenu() {
        System.out.println("\n----- CANTEEN MENU -----");
        for (int i = 0; i < count; i++) {
            System.out.print((i + 1) + ". ");
            items[i].displayDetails();
        }
    }

    public MenuItem findItem(String name) {
        if (name == null) {
            return null;
        }
        for (int i = 0; i < count; i++) {
            if (items[i].getName().equalsIgnoreCase(name.trim())) {
                return items[i];
            }
        }
        return null;
    }

    public int getItemIndex(String name) {
        if (name == null) {
            return -1;
        }
        for (int i = 0; i < count; i++) {
            if (items[i].getName().equalsIgnoreCase(name.trim())) {
                return i;
            }
        }
        return -1;
    }

    public int getItemCount() {
        return count;
    }

    // Inner class: displays a small summary of the menu.
    public class MenuSummary {
        public void displaySummary() {
            System.out.println("Total menu items: " + count);
        }
    }
}
