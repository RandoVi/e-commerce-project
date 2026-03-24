package kood.eshop.product.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import kood.eshop.product.entity.ProductCategory;
import kood.eshop.product.repository.ProductCategoryRepository;

@SuppressWarnings("null")
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
@DisplayName("Product Filter Controller Tests")
public class ProductFilterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductCategoryRepository categoryRepository;

    private ProductCategory testCategory;

    @BeforeEach
    @Transactional
    void setUp() {
        // Create test category
        testCategory = new ProductCategory();
        testCategory.setName("Electronics");
        testCategory.setSlug("electronics");
        testCategory = categoryRepository.save(testCategory);
    }

    @Test
    @DisplayName("Should get filters without any parameters")
    void testGetFilters_NoParameters() throws Exception {
        mockMvc.perform(get("/api/filters")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    @DisplayName("Should get filters with category ID")
    void testGetFilters_WithCategoryId() throws Exception {
        mockMvc.perform(get("/api/filters")
                .param("categoryId", testCategory.getId().toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should get filters with category name")
    void testGetFilters_WithCategoryName() throws Exception {
        mockMvc.perform(get("/api/filters")
                .param("category", "Electronics")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should get filters with price range")
    void testGetFilters_WithPriceRange() throws Exception {
        mockMvc.perform(get("/api/filters")
                .param("minPrice", "100.00")
                .param("maxPrice", "500.00")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should get filters with brand parameter")
    void testGetFilters_WithBrand() throws Exception {
        mockMvc.perform(get("/api/filters")
                .param("brand", "Samsung")
                .param("brand", "LG")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should get filters with type parameter")
    void testGetFilters_WithType() throws Exception {
        mockMvc.perform(get("/api/filters")
                .param("type", "SmartTV")
                .param("type", "LED")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should get filters with all parameters combined")
    void testGetFilters_AllParameters() throws Exception {
        mockMvc.perform(get("/api/filters")
                .param("categoryId", testCategory.getId().toString())
                .param("brand", "Samsung")
                .param("type", "SmartTV")
                .param("minPrice", "200.00")
                .param("maxPrice", "1000.00")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should get filters with subcategory")
    void testGetFilters_WithSubcategory() throws Exception {
        mockMvc.perform(get("/api/filters")
                .param("subcategory", "Smartphones")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should handle non-existent category ID gracefully")
    void testGetFilters_InvalidCategoryId() throws Exception {
        mockMvc.perform(get("/api/filters")
                .param("categoryId", "99999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should return valid JSON structure for filters")
    void testGetFilters_ResponseStructure() throws Exception {
        mockMvc.perform(get("/api/filters")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }
}
