package kood.eshop.product.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import kood.eshop.product.dto.ProductBrandDTO;
import kood.eshop.product.entity.ProductBrand;
import kood.eshop.product.repository.ProductBrandRepository;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.product.repository.ProductTypeRepository;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
public class ProductVariationsTest {

    @InjectMocks
    private ProductBrandService productBrandService;

    @Mock
    private ProductBrandRepository productBrandRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductCategoryRepository productCategoryRepository;

    @Mock
    private ProductBrandRepository productBrandRepository2;

    @Mock
    private ProductTypeRepository productTypeRepository;

    private ProductBrand testProductBrand;
    private ProductBrandDTO testProductBrandDTO;
    private Instant testTime;

    @BeforeEach
    void setUp() {
        testTime = Instant.now();
        testProductBrand = new ProductBrand();
        testProductBrand.setId(1L);
        testProductBrand.setName("Fake Brand");
        testProductBrand.setCreatedAt(testTime);

        testProductBrandDTO = new ProductBrandDTO(1L, "Fake Brand", testTime);
    }

    @Test
    void createProductBrand() {
        when(productBrandRepository.save(any(ProductBrand.class))).thenReturn(testProductBrand);
        ProductBrandDTO result = productBrandService.createProductBrand(testProductBrandDTO);
        assertNotNull(result);
        assertEquals("Fake Brand", result.getName());
        verify(productBrandRepository, times(1)).save(any(ProductBrand.class));
    }

    @Test
    void getAllProductBrands() {
        List<ProductBrand> brands = Arrays.asList(testProductBrand);
        when(productBrandRepository.findAll()).thenReturn(brands);
        List<ProductBrandDTO> result = productBrandService.getAllProductBrands();
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Fake Brand", result.get(0).getName());
        verify(productBrandRepository, times(1)).findAll();
    }

    @Test
    void getProductBrandById_Success() {
        when(productBrandRepository.findById(1L)).thenReturn(Optional.of(testProductBrand));
        Optional<ProductBrandDTO> result = productBrandService.getProductBrandById(1L);
        assertNotNull(result);
        assertEquals("Fake Brand", result.get().getName());
        verify(productBrandRepository, times(1)).findById(1L);
    }

    @Test
    void getProductBrandById_NotFound() {
        when(productBrandRepository.findById(999L)).thenReturn(Optional.empty());
        Optional<ProductBrandDTO> result = productBrandService.getProductBrandById(999L);
        assertFalse(result.isPresent());
        verify(productBrandRepository, times(1)).findById(999L);
    }

    @Test
    void updateProductBrand_Success() {
        ProductBrandDTO updateDTO = new ProductBrandDTO(1L, "Real Fake Brand",
                testTime);
        when(productBrandRepository.findById(1L)).thenReturn(Optional.of(testProductBrand));
        when(productBrandRepository.save(any(ProductBrand.class))).thenReturn(testProductBrand);
        ProductBrandDTO result = productBrandService.updateProductBrand(1L,
                updateDTO);
        assertNotNull(result);
        assertEquals(updateDTO.getName(), result.getName());
        verify(productBrandRepository, times(1)).findById(1L);
        verify(productBrandRepository, times(1)).save(any(ProductBrand.class));
    }

    @Test
    void updateProductBrand_NotFound() {
        when(productBrandRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> productBrandService.updateProductBrand(999L, testProductBrandDTO));
        verify(productBrandRepository, times(1)).findById(999L);
    }

    @Test
    void deleteProductBrand_Success() {
        productBrandService.deleteProductBrand(1L);
        verify(productBrandRepository, times(1)).deleteById(1L);
    }
}
