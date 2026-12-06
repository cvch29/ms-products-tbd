package com.miorg.products.service;

import com.miorg.products.domain.Product;
import com.miorg.products.domain.ProductRequest;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Repositorio en memoria (thread-safe). Suficiente para el servicio de referencia;
 * en un servicio real se reemplaza por persistencia (JPA, Cosmos, etc.).
 */
@Service
public class ProductService {

    private final Map<UUID, Product> store = new ConcurrentHashMap<>();

    public ProductService() {
        create(new ProductRequest("SKU-001", "Teclado mecánico", new BigDecimal("199.90"), 25));
        create(new ProductRequest("SKU-002", "Mouse inalámbrico", new BigDecimal("79.50"), 100));
    }

    public List<Product> findAll() {
        return store.values().stream().sorted(Comparator.comparing(Product::sku)).toList();
    }

    public Product findById(UUID id) {
        Product product = store.get(id);
        if (product == null) {
            throw new ProductNotFoundException(id);
        }
        return product;
    }

    public synchronized Product create(ProductRequest request) {
        ensureSkuIsFree(request.sku(), null);
        Product product = Product.from(request);
        store.put(product.id(), product);
        return product;
    }

    public synchronized Product update(UUID id, ProductRequest request) {
        Product current = findById(id);
        ensureSkuIsFree(request.sku(), id);
        Product updated = current.withData(request);
        store.put(id, updated);
        return updated;
    }

    public void delete(UUID id) {
        if (store.remove(id) == null) {
            throw new ProductNotFoundException(id);
        }
    }

    private void ensureSkuIsFree(String sku, UUID ownerId) {
        boolean taken = store.values().stream()
                .anyMatch(p -> p.sku().equalsIgnoreCase(sku) && !p.id().equals(ownerId));
        if (taken) {
            throw new DuplicateSkuException(sku);
        }
    }
}
