package com.miorg.products.persistence;

import com.miorg.products.domain.ProductSearch;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<ProductEntity> matching(ProductSearch search) {
        List<Specification<ProductEntity>> specs = new ArrayList<>();
        if (search.q() != null && !search.q().isBlank()) {
            String like = "%" + escape(search.q().strip().toLowerCase(Locale.ROOT)) + "%";
            specs.add((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), like, '\\'),
                    cb.like(cb.lower(root.get("sku")), like, '\\')));
        }
        if (search.category() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("category"), search.category()));
        }
        if (search.minPrice() != null) {
            specs.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), search.minPrice()));
        }
        if (search.maxPrice() != null) {
            specs.add((root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), search.maxPrice()));
        }
        if (search.inStock() != null) {
            specs.add((root, query, cb) -> search.inStock()
                    ? cb.greaterThan(root.get("stock"), 0)
                    : cb.equal(root.get("stock"), 0));
        }
        return Specification.allOf(specs);
    }

    static String escape(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
