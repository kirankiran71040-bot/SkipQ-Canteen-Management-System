package com.canteen.order;

import com.canteen.exception.LowWalletBalanceException;
import com.canteen.menu.MenuItem;
import com.canteen.menu.MenuManager;

public class StudentOrder {
    private final MenuItem item;
    private final int quantity;
    private final String spiceLevel;
    private final double totalAmount;
    private OrderStatus status;

   // Input format: ItemName:Quantity:SpiceLevel
   public StudentOrder(String orderInput, double walletBalance,
                       MenuManager menuManager)
           throws LowWalletBalanceException {

       if (orderInput == null || menuManager == null) {
           throw new IllegalArgumentException("Order input and menu cannot be null.");
       }
       if (walletBalance < 0) {
           throw new IllegalArgumentException("Wallet balance cannot be negative.");
       }

       String[] parts = orderInput.trim().split(":", -1);
       if (parts.length != 3) {
           throw new IllegalArgumentException(
                   "Use the format ItemName:Quantity:SpiceLevel");
       }

       String itemName = parts[0].trim();
       String quantityText = parts[1].trim();
       String spice = parts[2].trim().toUpperCase();

       if (itemName.isEmpty() || spice.isEmpty()) {
           throw new IllegalArgumentException("Item name and spice level are required.");
       }

       int requestedQuantity;
       try {
           requestedQuantity = Integer.parseInt(quantityText);
       } catch (NumberFormatException exception) {
           throw new IllegalArgumentException("Quantity must be a whole number.");
       }

       if (requestedQuantity <= 0) {
           throw new IllegalArgumentException("Quantity must be greater than zero.");
       }

       MenuItem foundItem = menuManager.findItem(itemName);
       if (foundItem == null) {
           throw new IllegalArgumentException("Item is not available in the menu.");
       }





        double amount;
        if (foundItem instanceof Payable) {
            amount = ((Payable) foundItem).calculatePayment(requestedQuantity);
        } else {
            amount = foundItem.getPrice() * requestedQuantity;
        }

        if (walletBalance < amount) {
            throw new LowWalletBalanceException("Insufficient wallet balance.");
        }

        this.item = foundItem;
        this.quantity = requestedQuantity;
        this.spiceLevel = spice;
        this.totalAmount = amount;
        this.status = OrderStatus.PLACED;
    }

    public MenuItem getItem() {
        return item;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Order status cannot be null.");
        }
        this.status = status;
    }

    public void displayOrder() {
        System.out.println("Order: " + item.getName()
                + " | Quantity: " + quantity
                + " | Spice: " + spiceLevel
                + " | Amount: Rs. " + totalAmount
                + " | Status: " + status);
    }
}
