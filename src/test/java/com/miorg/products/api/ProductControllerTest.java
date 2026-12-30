package com.miorg.products.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.miorg.products.service.ProductService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMetrics
class ProductControllerTest {

    private static final String BASE = "/api/v1/products";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CacheManager cacheManager;

    @Test
    void listsProducts() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$[0].category").isString());
    }

    @Test
    void fullCrudLifecycle() throws Exception {
        String id = create("{\"sku\":\"SKU-IT-1\",\"name\":\"Audífonos\",\"price\":59.90,\"stock\":3,\"category\":\"Audio\"}");

        mvc.perform(get(BASE + "/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.sku").value("SKU-IT-1"))
                .andExpect(jsonPath("$.slug").value("audifonos")).andExpect(jsonPath("$.category").value("audio"));

        mvc.perform(put(BASE + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"SKU-IT-1\",\"name\":\"Audífonos BT\",\"price\":69.90,\"stock\":2}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Audífonos BT"))
                .andExpect(jsonPath("$.category").value("general"));

        mvc.perform(delete(BASE + "/" + id)).andExpect(status().isNoContent());
        mvc.perform(get(BASE + "/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void patchUpdatesPartiallyAndEvictsCache() throws Exception {
        String id = create("{\"sku\":\"SKU-IT-2\",\"name\":\"Webcam\",\"price\":89.00,\"stock\":4}");
        mvc.perform(get(BASE + "/" + id)).andExpect(status().isOk());
        assertThat(cacheManager.getCache(ProductService.PRODUCTS_CACHE).get(UUID.fromString(id))).isNotNull();

        mvc.perform(patch(BASE + "/" + id).contentType(MediaType.APPLICATION_JSON).content("{\"price\":79.00}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.price").value(79.00))
                .andExpect(jsonPath("$.name").value("Webcam"));
        assertThat(cacheManager.getCache(ProductService.PRODUCTS_CACHE).get(UUID.fromString(id))).isNull();

        mvc.perform(get(BASE + "/" + id)).andExpect(jsonPath("$.price").value(79.00));

        mvc.perform(patch(BASE + "/" + id).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.body").exists());
        mvc.perform(patch(BASE + "/" + id).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void stockMovementsAdjustStockAndRejectOverdraft() throws Exception {
        String id = create("{\"sku\":\"SKU-IT-3\",\"name\":\"Router\",\"price\":150.00,\"stock\":2}");

        mvc.perform(post(BASE + "/" + id + "/stock-movements").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"delta\":5,\"reason\":\"compra\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(7));

        mvc.perform(post(BASE + "/" + id + "/stock-movements").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"delta\":-8}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("SKU-IT-3")));

        mvc.perform(post(BASE + "/" + id + "/stock-movements").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"delta\":0}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.delta").exists());

        mvc.perform(post(BASE + "/" + id + "/stock-movements").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.delta").exists());
    }

    @Test
    void searchFiltersPaginatesAndValidates() throws Exception {
        mvc.perform(get(BASE + "/search").param("category", "perifericos").param("size", "1").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].sku").value("SKU-001"))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

        mvc.perform(get(BASE + "/search").param("maxPrice", "100"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[*].price", everyItem(lessThanOrEqualTo(100.0))));

        mvc.perform(get(BASE + "/search").param("size", "0")).andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.size").exists());
        mvc.perform(get(BASE + "/search").param("sort", "password")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sort").exists());
        mvc.perform(get(BASE + "/search").param("minPrice", "10").param("maxPrice", "5"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.minPrice").exists());
        mvc.perform(get(BASE + "/search").param("minPrice", "abc")).andExpect(status().isBadRequest());
    }

    @Test
    void findsBySkuAndListsLowStock() throws Exception {
        mvc.perform(get(BASE + "/sku/sku-002")).andExpect(status().isOk()).andExpect(jsonPath("$.sku").value("SKU-002"));
        mvc.perform(get(BASE + "/sku/SKU-404")).andExpect(status().isNotFound());
        mvc.perform(get(BASE + "/sku/---")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.sku").exists());

        mvc.perform(get(BASE + "/low-stock")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].stock", everyItem(lessThanOrEqualTo(5))));
    }

    @Test
    void summaryIsCachedAndEvictedOnWrites() throws Exception {
        mvc.perform(get(BASE + "/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").isNumber())
                .andExpect(jsonPath("$.lowStockThreshold").value(5))
                .andExpect(jsonPath("$.productsByCategory.perifericos").isNumber());
        assertThat(cacheManager.getCache(ProductService.SUMMARY_CACHE).get("all")).isNotNull();

        create("{\"sku\":\"SKU-IT-4\",\"name\":\"Mousepad\",\"price\":15.00,\"stock\":40}");
        assertThat(cacheManager.getCache(ProductService.SUMMARY_CACHE).get("all")).isNull();
    }

    @Test
    void rejectsInvalidPayload() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"x\",\"name\":\"\",\"price\":0,\"stock\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sku").exists())
                .andExpect(jsonPath("$.errors.price").exists());
    }

    @Test
    void rejectsSkuThatCannotBeNormalized() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"---\",\"name\":\"Guiones\",\"price\":1.00,\"stock\":1}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.sku").exists());
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{\"sku\":"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void duplicateSkuReturnsConflict() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"SKU-001\",\"name\":\"Dup\",\"price\":1.00,\"stock\":1}"))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidIdReturnsBadRequest() throws Exception {
        mvc.perform(get(BASE + "/no-es-uuid")).andExpect(status().isBadRequest());
    }

    @Test
    void exposesProbesMetricsAndContract() throws Exception {
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/prometheus")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("cache_gets_total")));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/products/{id}/stock-movements']").exists());
    }

    private String create(String json) throws Exception {
        String body = mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }
}
