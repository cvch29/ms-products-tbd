package com.miorg.products.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.miorg.products.config.ProductsProperties;
import com.miorg.products.domain.CatalogSummary;
import com.miorg.products.domain.Product;
import com.miorg.products.domain.ProductPage;
import com.miorg.products.domain.ProductPatch;
import com.miorg.products.domain.ProductRequest;
import com.miorg.products.domain.ProductSearch;
import com.miorg.products.domain.StockMovementRequest;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;

@DataJpaTest
@Import({ProductService.class, ProductServiceTest.Config.class})
class ProductServiceTest {

    @TestConfiguration
    static class Config {

        @Bean
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }

        @Bean
        ProductsProperties productsProperties() {
            return new ProductsProperties(5);
        }
    }

    @Autowired
    private ProductService service;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void seedsInitialCatalogSortedBySku() {
        assertThat(service.findAll()).extracting(Product::sku).containsExactly("SKU-001", "SKU-002", "SKU-003");
    }

    @Test
    void createsAndFindsProductWithDefaultCategory() {
        Product created = service.create(request("SKU-100", "Monitor"));
        assertThat(created.category()).isEqualTo(ProductService.DEFAULT_CATEGORY);
        assertThat(service.findById(created.id())).isEqualTo(created);
    }

    @Test
    void normalizesCategoryWithLibCommons() {
        Product created = service.create(new ProductRequest("SKU-101", "Parlante", new BigDecimal("30.00"), 1, "Audio Pro"));
        assertThat(created.category()).isEqualTo("audio-pro");
        Product blank = service.create(new ProductRequest("SKU-102", "Otro", new BigDecimal("30.00"), 1, "!!!"));
        assertThat(blank.category()).isEqualTo(ProductService.DEFAULT_CATEGORY);
    }

    @Test
    void rejectsDuplicateSkuIgnoringCase() {
        assertThatThrownBy(() -> service.create(request("sku-001", "Otro"))).isInstanceOf(DuplicateSkuException.class);
    }

    @Test
    void rejectsSkuThatCannotBeNormalized() {
        assertThatThrownBy(() -> service.create(request("---", "Otro")))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(ex -> assertThat(((InvalidRequestException) ex).field()).isEqualTo("sku"));
    }

    @Test
    void updatesProductKeepingId() {
        Product created = service.create(request("SKU-200", "Silla"));
        Product updated = service.update(created.id(), request("SKU-200", "Silla ergonómica"));
        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.name()).isEqualTo("Silla ergonómica");
        assertThat(updated.slug()).isEqualTo("silla-ergonomica");
    }

    @Test
    void updateRejectsSkuOfAnotherProduct() {
        Product created = service.create(request("SKU-300", "Lámpara"));
        assertThatThrownBy(() -> service.update(created.id(), request("SKU-001", "Lámpara")))
                .isInstanceOf(DuplicateSkuException.class);
    }

    @Test
    void updateUnknownFails() {
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() -> service.update(id, request("SKU-301", "X"))).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void patchesOnlyTheGivenFields() {
        Product created = service.create(request("SKU-350", "Base"));
        Product patched = service.patch(created.id(), new ProductPatch("Base elevada", null, null, "Escritorio"));
        assertThat(patched.name()).isEqualTo("Base elevada");
        assertThat(patched.slug()).isEqualTo("base-elevada");
        assertThat(patched.category()).isEqualTo("escritorio");
        assertThat(patched.price()).isEqualByComparingTo("10.00");
        assertThat(patched.stock()).isEqualTo(5);

        Product priced = service.patch(created.id(), new ProductPatch(null, new BigDecimal("12.50"), 9, null));
        assertThat(priced.price()).isEqualByComparingTo("12.50");
        assertThat(priced.stock()).isEqualTo(9);
        assertThat(priced.name()).isEqualTo("Base elevada");
    }

    @Test
    void patchWithoutFieldsIsRejected() {
        Product created = service.create(request("SKU-351", "Vacío"));
        assertThatThrownBy(() -> service.patch(created.id(), new ProductPatch(null, null, null, null)))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void movesStockAndCountsMovements() {
        Product created = service.create(request("SKU-400", "Cable"));
        assertThat(service.moveStock(created.id(), new StockMovementRequest(7, "compra")).stock()).isEqualTo(12);
        assertThat(service.moveStock(created.id(), new StockMovementRequest(-12, "venta")).stock()).isZero();
        assertThat(meterRegistry.counter("products.stock.movements", "type", "in").count()).isEqualTo(1.0);
        assertThat(meterRegistry.counter("products.stock.movements", "type", "out").count()).isEqualTo(1.0);
    }

    @Test
    void rejectsInvalidStockMovements() {
        Product created = service.create(request("SKU-401", "Cargador"));
        UUID id = created.id();
        assertThatThrownBy(() -> service.moveStock(id, new StockMovementRequest(-6, null)))
                .isInstanceOf(InsufficientStockException.class).hasMessageContaining("SKU-401");
        assertThatThrownBy(() -> service.moveStock(id, new StockMovementRequest(0, null)))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.moveStock(id, new StockMovementRequest(1_000_000, null)))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void findsBySkuNormalizingInput() {
        assertThat(service.findBySku("sku 002").name()).isEqualTo("Mouse inalámbrico");
        assertThatThrownBy(() -> service.findBySku("SKU-999")).isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("SKU-999");
    }

    @Test
    void searchesWithFiltersPaginationAndSort() {
        ProductPage all = service.search(new ProductSearch(null, null, null, null, null), 0, 2, "price,desc");
        assertThat(all.totalItems()).isEqualTo(3);
        assertThat(all.totalPages()).isEqualTo(2);
        assertThat(all.items()).extracting(Product::sku).containsExactly("SKU-001", "SKU-002");

        ProductPage byText = service.search(new ProductSearch(" MOUSE ", null, null, null, null), 0, 20, "sku");
        assertThat(byText.items()).extracting(Product::sku).containsExactly("SKU-002");

        ProductPage byCategory = service.search(new ProductSearch(null, "Periféricos", new BigDecimal("50"),
                new BigDecimal("100"), true), 0, 20, "name,asc");
        assertThat(byCategory.items()).extracting(Product::sku).containsExactly("SKU-002");

        ProductPage outOfStock = service.search(new ProductSearch(null, null, null, null, false), 0, 20, "stock");
        assertThat(outOfStock.items()).isEmpty();

        ProductPage wildcard = service.search(new ProductSearch("100%_", null, null, null, null), 0, 20, "sku");
        assertThat(wildcard.items()).isEmpty();
    }

    @Test
    void searchRejectsInvertedPriceRange() {
        ProductSearch criteria = new ProductSearch(null, null, new BigDecimal("10"), new BigDecimal("5"), null);
        assertThatThrownBy(() -> service.search(criteria, 0, 20, "sku")).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void parsesSortExpressions() {
        assertThat(ProductService.parseSort("sku")).isEqualTo(Sort.by("sku"));
        assertThat(ProductService.parseSort("price, desc"))
                .isEqualTo(Sort.by(Sort.Direction.DESC, "price").and(Sort.by("sku")));
        assertThatThrownBy(() -> ProductService.parseSort("secret")).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> ProductService.parseSort("sku,asc,x")).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> ProductService.parseSort("sku,up")).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void listsLowStockAndSummarizesCatalog() {
        assertThat(service.lowStock()).extracting(Product::sku).containsExactly("SKU-003");

        CatalogSummary summary = service.summary();
        assertThat(summary.totalProducts()).isEqualTo(3);
        assertThat(summary.totalUnits()).isEqualTo(128);
        assertThat(summary.inventoryValue()).isEqualByComparingTo("13082.50");
        assertThat(summary.lowStockThreshold()).isEqualTo(5);
        assertThat(summary.lowStockProducts()).isEqualTo(1);
        assertThat(summary.productsByCategory()).containsExactly(
                org.assertj.core.api.Assertions.entry("accesorios", 1L),
                org.assertj.core.api.Assertions.entry("perifericos", 2L));
    }

    @Test
    void summaryOfEmptyCatalogIsZero() {
        service.findAll().forEach(p -> service.delete(p.id()));
        CatalogSummary summary = service.summary();
        assertThat(summary.totalUnits()).isZero();
        assertThat(summary.inventoryValue()).isEqualByComparingTo("0");
        assertThat(summary.productsByCategory()).isEmpty();
    }

    @Test
    void deletesProduct() {
        Product created = service.create(request("SKU-500", "Cable"));
        service.delete(created.id());
        assertThatThrownBy(() -> service.findById(created.id())).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void normalizesSkuAndBuildsSlugWithLibCommons() {
        Product created = service.create(request("SKU--600", "Teclado Ñandú Pro"));
        assertThat(created.sku()).isEqualTo("SKU-600");
        assertThat(created.slug()).isEqualTo("teclado-nandu-pro");
    }

    @Test
    void rejectsDuplicateSkuAfterNormalization() {
        assertThatThrownBy(() -> service.create(request("SKU--001", "Otro"))).isInstanceOf(DuplicateSkuException.class);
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
