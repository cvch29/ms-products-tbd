package com.miorg.products.api;

import com.miorg.products.domain.CatalogSummary;
import com.miorg.products.domain.Product;
import com.miorg.products.domain.ProductPage;
import com.miorg.products.domain.ProductPatch;
import com.miorg.products.domain.ProductRequest;
import com.miorg.products.domain.ProductSearch;
import com.miorg.products.domain.StockMovementRequest;
import com.miorg.products.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public List<Product> list() {
        return service.findAll();
    }

    @GetMapping("/search")
    public ProductPage search(
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(required = false) @Size(max = 40) String category,
            @RequestParam(required = false) @DecimalMin("0") BigDecimal minPrice,
            @RequestParam(required = false) @DecimalMin("0") BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "sku") @Size(max = 20) String sort) {
        return service.search(new ProductSearch(q, category, minPrice, maxPrice, inStock), page, size, sort);
    }

    @GetMapping("/low-stock")
    public List<Product> lowStock() {
        return service.lowStock();
    }

    @GetMapping("/summary")
    public CatalogSummary summary() {
        return service.summary();
    }

    @GetMapping("/sku/{sku}")
    public Product getBySku(@PathVariable @Size(max = 40) String sku) {
        return service.findBySku(sku);
    }

    @GetMapping("/{id}")
    public Product get(@PathVariable UUID id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<Product> create(@Valid @RequestBody ProductRequest request) {
        Product created = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/products/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public Product update(@PathVariable UUID id, @Valid @RequestBody ProductRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}")
    public Product patch(@PathVariable UUID id, @Valid @RequestBody ProductPatch patch) {
        return service.patch(id, patch);
    }

    @PostMapping("/{id}/stock-movements")
    public Product moveStock(@PathVariable UUID id, @Valid @RequestBody StockMovementRequest movement) {
        return service.moveStock(id, movement);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
