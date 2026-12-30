package com.miorg.products.service;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String sku, int stock, int delta) {
        super("Stock insuficiente para " + sku + ": hay " + stock + " y se pidió " + delta + ".");
    }
}
