package kood.eshop.product.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import kood.eshop.common.dto.PaginatedResponse;
import kood.eshop.product.dto.FetchProductDTO;
import kood.eshop.product.dto.ProductDTO;
import kood.eshop.product.dto.ProductSuggestionDTO;
import kood.eshop.product.service.ProductService;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    @GetMapping
    public ResponseEntity<List<FetchProductDTO>> getAllProducts() {
        List<FetchProductDTO> products = productService.getAllProducts();
        return ResponseEntity.ok(products);
    }

    @GetMapping("/featured-products")
    public ResponseEntity<List<FetchProductDTO>> getFeaturedProducts() {
        // Return featured products: best sellers with recency as tiebreaker
        List<FetchProductDTO> featuredProducts = productService.getFeaturedProducts();
        return ResponseEntity.ok(featuredProducts);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductDTO> createProduct(@Valid @RequestBody ProductDTO productDTO) {
        ProductDTO createdProduct = productService.createProduct(productDTO);
        return new ResponseEntity<>(createdProduct, HttpStatus.CREATED);
    }

    @GetMapping("/search")
    public ResponseEntity<PaginatedResponse<FetchProductDTO>> getProducts(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) List<String> brand,
            @RequestParam(required = false, name = "brandId") List<Long> brandIds,
            @RequestParam(required = false) List<String> type,
            @RequestParam(required = false, name = "typeIds") List<Long> typeIds,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Integer minWeight,
            @RequestParam(required = false) Integer maxWeight,
            @RequestParam(required = false) Double minDimension,
            @RequestParam(required = false) Double maxDimension,
            @RequestParam(required = false) String dimensionUnit,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sort) {
        Page<FetchProductDTO> productsPage = productService.findProducts(query, categoryId, brand, brandIds, type,
                typeIds, minPrice, maxPrice, minWeight, maxWeight, minDimension, maxDimension, dimensionUnit,
                inStock, page, pageSize, sort);

        // Convert Spring Data Page to PaginatedResponse
        PaginatedResponse<FetchProductDTO> response = new PaginatedResponse<>(
                productsPage.getContent(),
                productsPage.getNumber(),
                productsPage.getSize(),
                productsPage.getTotalElements(),
                productsPage.getTotalPages(),
                productsPage.isFirst(),
                productsPage.isLast());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/suggest")
    public ResponseEntity<List<ProductSuggestionDTO>> suggestProducts(@RequestParam String query) {
        return ResponseEntity.ok(productService.getSuggestions(query));
    }

    // Get product by ID with all details
    @GetMapping("/{id}")
    public ResponseEntity<FetchProductDTO> getProductById(@PathVariable Long id) {
        return productService.getProductById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductDTO> updateProduct(@PathVariable Long id,
            @Valid @RequestBody ProductDTO productDetails) {
        try {
            ProductDTO updatedProduct = productService.updateProduct(id, productDetails);
            return new ResponseEntity<>(updatedProduct, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        try {
            productService.deleteProduct(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }
}
