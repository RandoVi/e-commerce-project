package kood.eshop.product.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import kood.eshop.product.dto.FetchProductDTO;
import kood.eshop.product.service.ProductService;
import kood.security.auth.service.JwtService;
import kood.security.auth.repository.UserRepository;
import kood.security.ratelimit.RateLimitService;
import kood.security.ratelimit.RateLimitingService;

@SuppressWarnings("null")
@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
public class ProductControllerIntegrationTest {

    @Test
    @DisplayName("Should return list of all products")
    void getAllProducts_Success() throws Exception {
        FetchProductDTO product = new FetchProductDTO();
        product.setId(1L);
        product.setName("Test Product");
        product.setPrice(java.math.BigDecimal.valueOf(100));

        List<FetchProductDTO> productList = Collections.singletonList(product);
        when(productService.getAllProducts()).thenReturn(productList);

        mockMvc.perform(get("/api/products")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Test Product"))
                .andExpect(jsonPath("$[0].price").value(100));
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    // Mocking Security dependencies to satisfy ApplicationContext
    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RateLimitService rateLimitService;

    @MockitoBean
    private RateLimitingService rateLimitingService;

    @Test
    @DisplayName("Should return page of products")
    void getProducts_Success() throws Exception {
        FetchProductDTO product = new FetchProductDTO();
        product.setId(1L);
        product.setName("Test Product");
        product.setPrice(BigDecimal.valueOf(100));

        Page<FetchProductDTO> productPage = new PageImpl<>(Objects.requireNonNull(Collections.singletonList(product)));

        when(productService.findProducts(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(productPage);

        mockMvc.perform(get("/api/products/search")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Test Product"))
                .andExpect(jsonPath("$.content[0].price").value(100));
    }

    @Test
    @DisplayName("Should return product by ID")
    void getProductById_Success() throws Exception {
        FetchProductDTO product = new FetchProductDTO();
        product.setId(1L);
        product.setName("Test Product");
        product.setPrice(BigDecimal.valueOf(100));

        when(productService.getProductById(1L)).thenReturn(Optional.of(product));

        mockMvc.perform(get("/api/products/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Product"));
    }

    @Test
    @DisplayName("Should return 404 when product not found")
    void getProductById_NotFound() throws Exception {
        when(productService.getProductById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/products/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }
}
