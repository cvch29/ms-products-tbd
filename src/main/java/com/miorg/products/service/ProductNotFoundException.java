package com.miorg.products.service;

import java.util.UUID;

public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(UUID id) {
        super("Producto " + id + " no existe.");
    }
}
