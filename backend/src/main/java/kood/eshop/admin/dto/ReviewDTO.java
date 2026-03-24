package kood.eshop.admin.dto;

import java.time.Instant;

public record ReviewDTO(
                Long id,
                Long productId,
                String productName,
                String productSku,
                Long userId,
                String userEmail,
                String userName,
                Integer rating,
                String comment,
                String status,
                boolean verifiedPurchase,
                Instant createdAt) {
}
