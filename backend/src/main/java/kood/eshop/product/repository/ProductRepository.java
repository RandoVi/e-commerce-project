package kood.eshop.product.repository;

import kood.eshop.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.data.jpa.domain.Specification;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT p FROM Product p WHERE p.id = :id")
        Optional<Product> findByIdForUpdate(@Param("id") Long id);

        @Query("SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.productTypes WHERE p.id = :id")
        Optional<Product> findByIdWithTypes(@Param("id") Long id);

        @Query("SELECT DISTINCT p FROM Product p " +
                        "LEFT JOIN FETCH p.productBrand " +
                        "LEFT JOIN FETCH p.productCategory " +
                        "LEFT JOIN FETCH p.productTypes " +
                        "LEFT JOIN FETCH p.images")
        List<Product> findAllWithDetails();

        @Query("SELECT img.imageUrl FROM ProductImage img WHERE img.product.id = :productId AND img.isPrimary = true")
        String findMainImageUrlByProductId(@Param("productId") Long productId);

        @Query("SELECT DISTINCT p FROM Product p " +
                        "LEFT JOIN FETCH p.productBrand " +
                        "LEFT JOIN FETCH p.productCategory " +
                        "LEFT JOIN FETCH p.productTypes " +
                        "LEFT JOIN FETCH p.images " +
                        "WHERE p.id = :id")
        Optional<Product> findByIdWithAllDetails(@Param("id") Long id);

        @Override
        @EntityGraph(attributePaths = { "productBrand", "productCategory", "productTypes", "images" })
        @NonNull
        Page<Product> findAll(@Nullable Specification<Product> spec, @NonNull Pageable pageable);

        @Override
        @EntityGraph(attributePaths = { "productBrand", "productCategory", "productTypes", "images" })
        @NonNull
        Page<Product> findAll(@NonNull Pageable pageable);

        /**
         * Count products with quantity less than a threshold and greater than zero
         */
        @Query("SELECT COUNT(p) FROM Product p WHERE p.quantity < :threshold AND p.quantity > 0")
        long countByQuantityLessThanAndQuantityGreaterThan(@Param("threshold") int threshold, int zero);

        /**
         * Count products with a specific quantity
         */
        @Query("SELECT COUNT(p) FROM Product p WHERE p.quantity = :quantity")
        long countByQuantity(@Param("quantity") int quantity);

        // ===== FACETED SEARCH QUERIES FOR MULTIPLE FILTERS =====

        /**
         * Get brands filtered by category and types (handles multiple type selections)
         * Pass null for types if no filtering needed
         */
        @Query("SELECT p.productBrand.name, COUNT(p) FROM Product p " +
                        "WHERE p.productBrand IS NOT NULL " +
                        "AND (:category IS NULL OR p.productCategory.name = :category) " +
                        "AND (:types IS NULL OR EXISTS (SELECT 1 FROM p.productTypes pt WHERE pt.name IN :types)) " +
                        "GROUP BY p.productBrand.name ORDER BY COUNT(p) DESC")
        List<Object[]> findBrandsWithCountsByFilters(@Param("category") String category,
                        @Param("types") List<String> types);

        /**
         * Get types filtered by category and brands (handles multiple brand selections)
         * Pass null for brands if no filtering needed
         */
        @Query("SELECT pt.name, COUNT(DISTINCT p.id) FROM ProductType pt " +
                        "JOIN pt.products p " +
                        "WHERE (:category IS NULL OR p.productCategory.name = :category) " +
                        "AND (:brands IS NULL OR p.productBrand.name IN :brands) " +
                        "GROUP BY pt.name ORDER BY COUNT(DISTINCT p.id) DESC")
        List<Object[]> findTypesWithCountsByFilters(@Param("category") String category,
                        @Param("brands") List<String> brands);

        /**
         * Get categories filtered by brands and types (handles multiple selections)
         * Pass null for brands/types if no filtering needed
         */
        @Query("SELECT p.productCategory.name, COUNT(p) FROM Product p " +
                        "WHERE p.productCategory IS NOT NULL " +
                        "AND (:brands IS NULL OR p.productBrand.name IN :brands) " +
                        "AND (:types IS NULL OR EXISTS (SELECT 1 FROM p.productTypes pt WHERE pt.name IN :types)) " +
                        "GROUP BY p.productCategory.name ORDER BY COUNT(p) DESC")
        List<Object[]> findCategoriesWithCountsByFilters(@Param("brands") List<String> brands,
                        @Param("types") List<String> types);

        /**
         * Get price range filtered by category, brands, and types (handles multiple
         * selections)
         * Pass null for brands/types if no filtering needed
         */
        @Query("SELECT MIN(p.price), MAX(p.price) FROM Product p " +
                        "WHERE (:category IS NULL OR p.productCategory.name = :category) " +
                        "AND (:brands IS NULL OR p.productBrand.name IN :brands) " +
                        "AND (:types IS NULL OR EXISTS (SELECT 1 FROM p.productTypes pt WHERE pt.name IN :types))")
        Object[] findPriceRangeByFilters(@Param("category") String category, @Param("brands") List<String> brands,
                        @Param("types") List<String> types);

        /**
         * Find product by SKU (case-insensitive)
         */
        @Query("SELECT p FROM Product p WHERE LOWER(p.sku) = LOWER(:sku)")
        Optional<Product> findBySkuIgnoreCase(@Param("sku") String sku);

        /**
         * Get featured products: best sellers by quantity sold, with recency as
         * tiebreaker
         * Uses subquery to avoid GROUP BY complexity and returns top 6 products
         * Note: Native SQL query, so relationships must be eagerly fetched in service
         */
        @Query(value = "SELECT p.* FROM product p " +
                        "LEFT JOIN (SELECT product_id, SUM(quantity) as total_sold FROM order_item GROUP BY product_id) oi "
                        +
                        "ON p.id = oi.product_id " +
                        "ORDER BY COALESCE(oi.total_sold, 0) DESC, p.created_at DESC " +
                        "LIMIT 6", nativeQuery = true)
        List<Product> findFeaturedProducts();
}