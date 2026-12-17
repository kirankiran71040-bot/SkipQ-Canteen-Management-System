package com.canteen.exception;

public class ItemSoldOutException extends Exception {
    public ItemSoldOutException(String message) {
        super(message);
    }
}
