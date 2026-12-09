package com.corales.webdev2.catalog;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.corales.webdev2.catalog.model.Category;
import com.corales.webdev2.catalog.model.ProductStatus;
import com.corales.webdev2.catalog.repository.CategoryRepository;
import com.corales.webdev2.catalog.repository.ProductRepository;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:midterm-catalog;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
class ProductCatalogIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void clearCatalog() {
        jdbcTemplate.update("DELETE FROM products");
        jdbcTemplate.update("DELETE FROM categories");
    }

    @Test
    void categoryCrudRejectsDuplicateNamesAndReturnsConflictWhenNotEmpty() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Hardware","description":"Tools and equipment"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/categories/")))
                .andExpect(jsonPath("$.name").value("Hardware"))
                .andReturn();
        Long categoryId = locationId(created);

        mockMvc.perform(post("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Hardware","description":"Duplicate"}
                        """))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/categories/{id}", categoryId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Tools","description":"Updated"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Tools"));

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(productRequest("Hammer", "PROD-101", categoryId)))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/categories/{id}", categoryId))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/categories/{id}", categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Updated"));
    }

    @Test
    void productValidationNotFoundPaginationFilteringAndDeleteAreHandled() throws Exception {
        Category hardware = categoryRepository.saveAndFlush(new Category("Hardware", null));
        Category books = categoryRepository.saveAndFlush(new Category("Books", null));

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"X","sku":"lowercase","price":0,"stockQuantity":-1,"categoryId":null}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(org.hamcrest.Matchers.greaterThan(0)));

        mockMvc.perform(get("/api/products/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(productRequest("Zinc Hammer", "PROD-102", hardware.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        MvcResult secondProduct = mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(productRequest("Axe", "PROD-103", hardware.getId())))
                .andExpect(status().isCreated())
                .andReturn();
        Long secondProductId = locationId(secondProduct);

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(productRequest("Novel", "PROD-104", books.getId())))
                .andExpect(status().isCreated());

        assertEquals(3, productRepository.findByStatus(ProductStatus.ACTIVE, PageRequest.of(0, 10))
                .getTotalElements());
        assertEquals(1, productRepository.findBySku("PROD-102", PageRequest.of(0, 10))
                .getTotalElements());

        mockMvc.perform(get("/api/products")
                .param("page", "0")
                .param("size", "200")
                .param("sort", "name,asc")
                .param("categoryId", hardware.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Axe"))
                .andExpect(jsonPath("$.pageable.pageSize").value(100));

        mockMvc.perform(put("/api/products/{id}", secondProductId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(productRequest("Updated Axe", "PROD-103", hardware.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Axe"));

        mockMvc.perform(delete("/api/products/{id}", secondProductId))
                .andExpect(status().isNoContent());
    }

    @Test
    void duplicateSkuIsAConflictAndUnknownCategoryIsNotFound() throws Exception {
        Category category = categoryRepository.saveAndFlush(new Category("Audio", null));
        String request = productRequest("Speaker", "PROD-201", category.getId());

        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(productRequest("Radio", "PROD-202", 999999L)))
                .andExpect(status().isNotFound());
    }

    private String productRequest(String name, String sku, Long categoryId) {
        return """
                {"name":"%s","sku":"%s","price":12.50,"stockQuantity":3,"categoryId":%d}
                """.formatted(name, sku, categoryId);
    }

    private Long locationId(MvcResult result) {
        String location = result.getResponse().getHeader("Location");
        return Long.valueOf(location.substring(location.lastIndexOf('/') + 1));
    }
}
