package kood.eshop.admin.dto;

import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Update Product Request
 */
public record UpdateProductRequest(
                @NotBlank(message = "Product name is required") @Size(max = 255, message = "Product name must not exceed 255 characters") String name,
                @NotBlank(message = "Product description is required") String description,
                @NotNull(message = "Price is required") @DecimalMin(value = "0.00", inclusive = false, message = "Price must be greater than 0") BigDecimal price,
                @Min(value = 0, message = "Quantity cannot be negative") int quantity,
                @NotBlank(message = "SKU is required") @Size(max = 100, message = "SKU must not exceed 100 characters") String sku,
                @Size(max = 100, message = "Brand name must not exceed 100 characters") String brand,
                @NotNull(message = "Category is required") Long categoryId,
                @NotEmpty(message = "At least one product type is required") List<Long> typeIds,
                List<String> imageUrls,
                boolean active,
                Integer lengthMm,
                Integer widthMm,
                Integer heightMm,
                Integer weightGrams) {
}
