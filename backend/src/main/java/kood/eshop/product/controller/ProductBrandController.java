package kood.eshop.product.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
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
import org.springframework.web.bind.annotation.RestController;

import kood.eshop.product.dto.ProductBrandDTO;
import kood.eshop.product.service.ProductBrandService;

@RestController
@RequestMapping("/api/brands")
public class ProductBrandController {

    @Autowired
    private ProductBrandService productBrandService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductBrandDTO> createBrand(@Valid @RequestBody ProductBrandDTO productBrandDTO) {
        ProductBrandDTO createdBrand = productBrandService.createProductBrand(productBrandDTO);
        return new ResponseEntity<>(createdBrand, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<ProductBrandDTO>> getAllBrands() {
        List<ProductBrandDTO> brands = productBrandService.getAllProductBrands();
        return new ResponseEntity<>(brands, HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductBrandDTO> getBrandById(@PathVariable Long id) {
        Optional<ProductBrandDTO> brand = productBrandService.getProductBrandById(id);
        return brand.map(value -> new ResponseEntity<>(value, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductBrandDTO> updateBrand(@PathVariable Long id,
            @Valid @RequestBody ProductBrandDTO brandDetails) {
        try {
            ProductBrandDTO updatedBrand = productBrandService.updateProductBrand(id, brandDetails);
            return new ResponseEntity<>(updatedBrand, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteBrand(@PathVariable Long id) {
        try {
            productBrandService.deleteProductBrand(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }
}
