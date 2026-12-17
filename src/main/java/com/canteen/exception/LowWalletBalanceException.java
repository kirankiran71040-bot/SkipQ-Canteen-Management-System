package com.canteen.exception;

public class LowWalletBalanceException extends Exception {
    public LowWalletBalanceException(String message) {
        super(message);
    }
}
