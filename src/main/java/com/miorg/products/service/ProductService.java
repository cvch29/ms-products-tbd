package com.miorg.products.service;

import com.miorg.commons.Skus;
import com.miorg.commons.Slugs;
import com.miorg.products.config.ProductsProperties;
import com.miorg.products.domain.CatalogSummary;
import com.miorg.products.domain.Product;
import com.miorg.products.domain.ProductPage;
import com.miorg.products.domain.ProductPatch;
import com.miorg.products.domain.ProductRequest;
import com.miorg.products.domain.ProductSearch;
import com.miorg.products.domain.StockMovementRequest;
import com.miorg.products.persistence.ProductEntity;
import com.miorg.products.persistence.ProductRepository;
import com.miorg.products.persistence.ProductSpecifications;
import io.micrometer.core.instrument.MeterRegistry;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    public static final String PRODUCTS_CACHE = "products";
    public static final String SUMMARY_CACHE = "catalog-summary";
    public static final String DEFAULT_CATEGORY = "general";
    static final int MAX_STOCK = 1_000_000;
    static final Set<String> SORTABLE = Set.of("sku", "name", "price", "stock", "updatedAt");

    private final ProductRepository repository;
    private final ProductsProperties properties;
    private final MeterRegistry meterRegistry;

    public ProductService(ProductRepository repository, ProductsProperties properties, MeterRegistry meterRegistry) {
        this.repository = repository;
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    public List<Product> findAll() {
        return repository.findAll(Sort.by("sku")).stream().map(ProductEntity::toProduct).toList();
    }

    @Cacheable(cacheNames = PRODUCTS_CACHE, key = "#id")
    public Product findById(UUID id) {
        return load(id).toProduct();
    }

    public Product findBySku(String sku) {
        String normalized = normalizeSku(sku);
        return repository.findBySku(normalized).map(ProductEntity::toProduct)
                .orElseThrow(() -> new ProductNotFoundException(normalized));
    }

    public ProductPage search(ProductSearch criteria, int page, int size, String sort) {
        if (criteria.minPrice() != null && criteria.maxPrice() != null
                && criteria.minPrice().compareTo(criteria.maxPrice()) > 0) {
            throw new InvalidRequestException("minPrice", "minPrice no puede ser mayor que maxPrice");
        }
        ProductSearch normalized = new ProductSearch(criteria.q(),
                criteria.category() == null ? null : normalizeCategory(criteria.category()),
                criteria.minPrice(), criteria.maxPrice(), criteria.inStock());
        Page<ProductEntity> result = repository.findAll(ProductSpecifications.matching(normalized),
                PageRequest.of(page, size, parseSort(sort)));
        return new ProductPage(result.getContent().stream().map(ProductEntity::toProduct).toList(), page, size,
                result.getTotalElements(), result.getTotalPages());
    }

    public List<Product> lowStock() {
        return repository.findByStockLessThanEqualOrderByStockAscSkuAsc(properties.lowStockThreshold()).stream()
                .map(ProductEntity::toProduct).toList();
    }

    @Cacheable(cacheNames = SUMMARY_CACHE, key = "'all'")
    public CatalogSummary summary() {
        Map<String, Long> byCategory = new LinkedHashMap<>();
        repository.countByCategory().forEach(c -> byCategory.put(c.getCategory(), c.getTotal()));
        Long units = repository.totalUnits();
        BigDecimal value = repository.inventoryValue();
        return new CatalogSummary(repository.count(), units == null ? 0 : units,
                (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP),
                properties.lowStockThreshold(),
                repository.countByStockLessThanEqual(properties.lowStockThreshold()), byCategory);
    }

    @Transactional
    @CacheEvict(cacheNames = SUMMARY_CACHE, allEntries = true)
    public Product create(ProductRequest request) {
        String sku = normalizeSku(request.sku());
        if (repository.existsBySku(sku)) {
            throw new DuplicateSkuException(sku);
        }
        ProductEntity entity = new ProductEntity(UUID.randomUUID());
        entity.setSku(sku);
        apply(entity, request);
        return repository.save(entity).toProduct();
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = PRODUCTS_CACHE, key = "#id"),
            @CacheEvict(cacheNames = SUMMARY_CACHE, allEntries = true)})
    public Product update(UUID id, ProductRequest request) {
        ProductEntity entity = load(id);
        String sku = normalizeSku(request.sku());
        if (repository.existsBySkuAndIdNot(sku, id)) {
            throw new DuplicateSkuException(sku);
        }
        entity.setSku(sku);
        apply(entity, request);
        return repository.save(entity).toProduct();
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = PRODUCTS_CACHE, key = "#id"),
            @CacheEvict(cacheNames = SUMMARY_CACHE, allEntries = true)})
    public Product patch(UUID id, ProductPatch patch) {
        if (patch.hasNoChanges()) {
            throw new InvalidRequestException("body", "Indica al menos un campo a modificar");
        }
        ProductEntity entity = load(id);
        if (patch.name() != null) {
            rename(entity, patch.name());
        }
        if (patch.category() != null) {
            entity.setCategory(normalizeCategory(patch.category()));
        }
        if (patch.price() != null) {
            entity.setPrice(patch.price());
        }
        if (patch.stock() != null) {
            entity.setStock(patch.stock());
        }
        entity.setUpdatedAt(Instant.now());
        return repository.save(entity).toProduct();
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = PRODUCTS_CACHE, key = "#id"),
            @CacheEvict(cacheNames = SUMMARY_CACHE, allEntries = true)})
    public Product moveStock(UUID id, StockMovementRequest movement) {
        int delta = movement.delta();
        if (delta == 0) {
            throw new InvalidRequestException("delta", "delta no puede ser 0");
        }
        ProductEntity entity = load(id);
        long next = (long) entity.getStock() + delta;
        if (next < 0) {
            throw new InsufficientStockException(entity.getSku(), entity.getStock(), delta);
        }
        if (next > MAX_STOCK) {
            throw new InvalidRequestException("delta", "el stock resultante no puede superar " + MAX_STOCK);
        }
        entity.setStock((int) next);
        entity.setUpdatedAt(Instant.now());
        Product saved = repository.save(entity).toProduct();
        meterRegistry.counter("products.stock.movements", "type", delta > 0 ? "in" : "out").increment();
        return saved;
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = PRODUCTS_CACHE, key = "#id"),
            @CacheEvict(cacheNames = SUMMARY_CACHE, allEntries = true)})
    public void delete(UUID id) {
        repository.delete(load(id));
    }

    static Sort parseSort(String sort) {
        String[] parts = sort.split(",", -1);
        String field = parts[0].strip();
        if (!SORTABLE.contains(field) || parts.length > 2) {
            throw new InvalidRequestException("sort", "sort debe ser <campo>[,asc|desc] con campo en " + SORTABLE);
        }
        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length == 2) {
            direction = Sort.Direction.fromOptionalString(parts[1].strip())
                    .orElseThrow(() -> new InvalidRequestException("sort", "la dirección debe ser asc o desc"));
        }
        Sort order = Sort.by(direction, field);
        return "sku".equals(field) ? order : order.and(Sort.by("sku"));
    }

    static String normalizeSku(String sku) {
        try {
            return Skus.normalize(sku);
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException("sku", "SKU inválido");
        }
    }

    static String normalizeCategory(String category) {
        String slug = Slugs.slugify(category);
        return slug.isEmpty() ? DEFAULT_CATEGORY : slug;
    }

    private ProductEntity load(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    private static void apply(ProductEntity entity, ProductRequest request) {
        rename(entity, request.name());
        entity.setCategory(request.category() == null ? DEFAULT_CATEGORY : normalizeCategory(request.category()));
        entity.setPrice(request.price());
        entity.setStock(request.stock());
        entity.setUpdatedAt(Instant.now());
    }

    private static void rename(ProductEntity entity, String name) {
        entity.setName(name);
        entity.setSlug(Slugs.slugify(name));
    }
}
