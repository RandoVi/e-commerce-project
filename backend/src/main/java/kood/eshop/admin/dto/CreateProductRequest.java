package kood.eshop.admin.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Create Product Request
 */
public record CreateProductRequest(
        String name,
        String description,
        BigDecimal price,
        int quantity,
        String sku,
        Long categoryId,
        String brand,
        List<String> imageUrls,
        int lengthMm,
        int widthMm,
        int heightMm,
        int weightGrams) {
}
