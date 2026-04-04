package kood.eshop.admin.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Update Product Request
 */
public record UpdateProductRequest(
        String name,
        String description,
        BigDecimal price,
        int quantity,
        String sku,
        String brand,
        Long categoryId,
        List<String> imageUrls,
        boolean active,
        Integer lengthMm,
        Integer widthMm,
        Integer heightMm,
        Integer weightGrams) {
}
