package kood.eshop.product.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import kood.eshop.product.dto.FetchProductDTO;
import kood.eshop.product.dto.ProductDTO;
import kood.eshop.product.dto.ProductSuggestionDTO;
import kood.eshop.product.service.ProductService;
import kood.security.auth.service.JwtService;
import kood.security.auth.repository.UserRepository;
import kood.security.ratelimit.RateLimitService;
import kood.security.ratelimit.RateLimitingService;

@SuppressWarnings("null")
public class ProductControllerIntegrationTest {

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private ProductService productService;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RateLimitService rateLimitService;

    @Mock
    private RateLimitingService rateLimitingService;

    @InjectMocks
    private ProductController productController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        mockMvc = MockMvcBuilders.standaloneSetup(productController).build();
    }

    @Test
    @DisplayName("Should return list of all products")
    void getAllProducts_Success() throws Exception {
        FetchProductDTO product = new FetchProductDTO();
        product.setId(1L);
        product.setName("Test Product");
        product.setPrice(java.math.BigDecimal.valueOf(100));

        List<FetchProductDTO> productList = Collections.singletonList(product);
        when(productService.getAllProducts()).thenReturn(productList);

        mockMvc.perform(get("/api/products").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Test Product"))
                .andExpect(jsonPath("$[0].price").value(100));
    }

    @Test
    @DisplayName("Should return page of products")
    void getProducts_Success() throws Exception {
        FetchProductDTO product = new FetchProductDTO();
        product.setId(1L);
        product.setName("Test Product");
        product.setPrice(BigDecimal.valueOf(100));

        Page<FetchProductDTO> productPage = new PageImpl<>(Objects.requireNonNull(Collections.singletonList(product)));

        when(productService.findProducts(any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(productPage);

        mockMvc.perform(get("/api/products/search").contentType(MediaType.APPLICATION_JSON))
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

        mockMvc.perform(get("/api/products/1").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Product"));
    }

    @Test
    @DisplayName("Should return 404 when product not found")
    void getProductById_NotFound() throws Exception {
        when(productService.getProductById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/products/999").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should return featured products")
    void getFeaturedProducts_Success() throws Exception {
        FetchProductDTO product = new FetchProductDTO();
        product.setId(2L);
        product.setName("Featured");
        product.setPrice(BigDecimal.valueOf(150));

        List<FetchProductDTO> list = Collections.singletonList(product);
        when(productService.getFeaturedProducts()).thenReturn(list);

        mockMvc.perform(get("/api/products/featured-products").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Featured"));
    }

    @Test
    @DisplayName("Should suggest products by query")
    void suggestProducts_Success() throws Exception {
        ProductSuggestionDTO suggestion = new ProductSuggestionDTO(1L, "SuggestMe", "Brand", "Cat", "cat-slug",
                Collections.emptyList(), "product");

        when(productService.getSuggestions("s"))
                .thenReturn(Collections.singletonList(suggestion));

        mockMvc.perform(get("/api/products/suggest").param("query", "s").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("SuggestMe"));
    }

    @Test
    @DisplayName("Should create product and return 201")
    void createProduct_Success() throws Exception {
        ProductDTO request = new ProductDTO();
        request.setName("New Prod");

        ProductDTO created = new ProductDTO();
        created.setId(10L);
        created.setName("New Prod");

        when(productService.createProduct(any())).thenReturn(created);

        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    @DisplayName("Should update product successfully")
    void updateProduct_Success() throws Exception {
        ProductDTO request = new ProductDTO();
        request.setName("Updated");

        ProductDTO updated = new ProductDTO();
        updated.setId(1L);
        updated.setName("Updated");

        when(productService.updateProduct(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(patch("/api/products/1").contentType(MediaType.APPLICATION_JSON)
                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated"));
    }

    @Test
    @DisplayName("Should return 404 when updating missing product")
    void updateProduct_NotFound() throws Exception {
        ProductDTO request = new ProductDTO();
        request.setName("Nope");

        when(productService.updateProduct(eq(999L), any())).thenThrow(new RuntimeException("Not found"));

        mockMvc.perform(patch("/api/products/999").contentType(MediaType.APPLICATION_JSON)
                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should delete product successfully")
    void deleteProduct_Success() throws Exception {
        doNothing().when(productService).deleteProduct(1L);

        mockMvc.perform(delete("/api/products/1")).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Should return 404 when deleting missing product")
    void deleteProduct_NotFound() throws Exception {
        doThrow(new RuntimeException("Not found")).when(productService).deleteProduct(999L);

        mockMvc.perform(delete("/api/products/999")).andExpect(status().isNotFound());
    }

}
