package kood.eshop.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Admin Product DTO
 */
public record AdminProductDTO(
                Long id,
                String name,
                String description,
                BigDecimal price,
                int quantity,
                String sku,
                Long categoryId,
                String categoryName,
                Long brandId,
                String brandName,
                List<String> imageUrls,
                boolean active,
                Instant createdAt,
                Instant updatedAt) {
}
