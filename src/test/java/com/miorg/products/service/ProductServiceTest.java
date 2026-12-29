package com.miorg.products.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.miorg.products.domain.Product;
import com.miorg.products.domain.ProductRequest;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProductServiceTest {

    private ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService();
    }

    @Test
    void seedsInitialCatalogSortedBySku() {
        assertThat(service.findAll()).extracting(Product::sku).containsExactly("SKU-001", "SKU-002");
    }

    @Test
    void createsAndFindsProduct() {
        Product created = service.create(request("SKU-100", "Monitor"));
        assertThat(service.findById(created.id())).isEqualTo(created);
    }

    @Test
    void rejectsDuplicateSkuIgnoringCase() {
        assertThatThrownBy(() -> service.create(request("sku-001", "Otro")))
                .isInstanceOf(DuplicateSkuException.class);
    }

    @Test
    void updatesProductKeepingId() {
        Product created = service.create(request("SKU-200", "Silla"));
        Product updated = service.update(created.id(), request("SKU-200", "Silla ergonómica"));
        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.name()).isEqualTo("Silla ergonómica");
    }

    @Test
    void updateRejectsSkuOfAnotherProduct() {
        Product created = service.create(request("SKU-300", "Lámpara"));
        assertThatThrownBy(() -> service.update(created.id(), request("SKU-001", "Lámpara")))
                .isInstanceOf(DuplicateSkuException.class);
    }

    @Test
    void deletesProduct() {
        Product created = service.create(request("SKU-400", "Cable"));
        service.delete(created.id());
        assertThatThrownBy(() -> service.findById(created.id())).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void normalizesSkuAndBuildsSlugWithLibCommons() {
        Product created = service.create(request("SKU--500", "Teclado Ñandú Pro"));
        assertThat(created.sku()).isEqualTo("SKU-500");
        assertThat(created.slug()).isEqualTo("teclado-nandu-pro");
    }

    @Test
    void rejectsDuplicateSkuAfterNormalization() {
        assertThatThrownBy(() -> service.create(request("SKU--001", "Otro")))
                .isInstanceOf(DuplicateSkuException.class);
    }

    @Test
    void deleteUnknownFails() {
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(ProductNotFoundException.class);
    }

    private static ProductRequest request(String sku, String name) {
        return new ProductRequest(sku, name, new BigDecimal("10.00"), 5);
    }
}
