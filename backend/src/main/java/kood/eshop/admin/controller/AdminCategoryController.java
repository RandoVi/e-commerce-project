package kood.eshop.admin.controller;

import jakarta.validation.Valid;
import java.util.List;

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

import kood.eshop.admin.dto.AdminProductDTO;
import kood.eshop.admin.service.AdminDashboardService;
import kood.eshop.product.dto.ProductCategoryDTO;
import kood.eshop.product.service.ProductCategoryService;

@RestController
@RequestMapping("/api/admin/categories")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCategoryController {

    private final ProductCategoryService productCategoryService;
    private final AdminDashboardService adminDashboardService;

    public AdminCategoryController(ProductCategoryService productCategoryService,
            AdminDashboardService adminDashboardService) {
        this.productCategoryService = productCategoryService;
        this.adminDashboardService = adminDashboardService;
    }

    @GetMapping
    public ResponseEntity<List<ProductCategoryDTO>> getAllCategories() {
        return ResponseEntity.ok(productCategoryService.getAllProductCategories());
    }

    @GetMapping("/{id}/products")
    public ResponseEntity<List<AdminProductDTO>> getProductsByCategory(@PathVariable Long id) {
        return ResponseEntity.ok(adminDashboardService.getProductsByCategory(id));
    }

    @PostMapping
    public ResponseEntity<ProductCategoryDTO> createCategory(@Valid @RequestBody ProductCategoryDTO dto) {
        return new ResponseEntity<>(productCategoryService.createProductCategory(dto), HttpStatus.CREATED);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProductCategoryDTO> updateCategory(@PathVariable Long id,
            @Valid @RequestBody ProductCategoryDTO dto) {
        return ResponseEntity.ok(productCategoryService.updateProductCategory(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        productCategoryService.deleteProductCategory(id);
        return ResponseEntity.noContent().build();
    }
}