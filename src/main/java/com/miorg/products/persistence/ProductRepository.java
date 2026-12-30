package com.miorg.products.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<ProductEntity, UUID>, JpaSpecificationExecutor<ProductEntity> {

    Optional<ProductEntity> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, UUID id);

    List<ProductEntity> findByStockLessThanEqualOrderByStockAscSkuAsc(int stock);

    long countByStockLessThanEqual(int stock);

    @Query("select sum(p.stock) from ProductEntity p")
    Long totalUnits();

    @Query("select sum(p.price * p.stock) from ProductEntity p")
    BigDecimal inventoryValue();

    @Query("select p.category as category, count(p) as total from ProductEntity p group by p.category order by p.category")
    List<CategoryCount> countByCategory();

    interface CategoryCount {

        String getCategory();

        long getTotal();
    }
}
