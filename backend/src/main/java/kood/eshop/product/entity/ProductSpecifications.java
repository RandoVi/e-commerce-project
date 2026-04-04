package kood.eshop.product.entity;

import java.util.ArrayList;
import java.util.Collection;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

public class ProductSpecifications {

    private ProductSpecifications() {
    }

    /**
     * Filter by category ID
     */
    public static Specification<Product> hasCategory(Long categoryId) {
        return (root, query, cb) -> categoryId == null ? null
                : cb.equal(root.get("productCategory").get("id"), categoryId);
    }

    /**
     * Filter by category name
     */
    public static Specification<Product> hasCategoryName(String categoryName) {
        return (root, query, cb) -> (categoryName == null || categoryName.isEmpty()) ? null
                : cb.equal(cb.lower(root.get("productCategory").get("name")), categoryName.toLowerCase());
    }

    /**
     * Filter by brand ID
     */
    public static Specification<Product> hasBrand(Long brandId) {
        return (root, query, cb) -> brandId == null ? null
                : cb.equal(root.get("productBrand").get("id"), brandId);
    }

    /**
     * Filter by brand name
     */
    public static Specification<Product> hasBrandName(String brandName) {
        return (root, query, cb) -> (brandName == null || brandName.isEmpty()) ? null
                : cb.equal(cb.lower(root.get("productBrand").get("name")), brandName.toLowerCase());
    }

    /**
     * Filter by multiple brand names
     */
    public static Specification<Product> hasBrandNameIn(Collection<String> brandNames) {
        return (root, query, cb) -> {
            if (brandNames == null || brandNames.isEmpty())
                return null;
            return cb.lower(root.get("productBrand").get("name"))
                    .in(brandNames.stream().map(String::toLowerCase).toList());
        };
    }

    /**
     * Filter by product type IDs (product has ANY of these types)
     */
    public static Specification<Product> hasAnyType(Collection<Long> typeIds) {
        return (root, query, cb) -> {
            if (typeIds == null || typeIds.isEmpty())
                return null;
            Join<Object, Object> typesJoin = root.join("productTypes");
            return typesJoin.get("id").in(typeIds);
        };
    }

    public static Specification<Product> hasAnyTypeName(Collection<String> typeNames) {
        return (root, query, cb) -> {
            if (typeNames == null || typeNames.isEmpty())
                return null;
            Join<Object, Object> typesJoin = root.join("productTypes");
            return cb.lower(typesJoin.get("name"))
                    .in(typeNames.stream().map(String::toLowerCase).toList());
        };
    }

    public static Specification<Product> nameContains(String search) {
        return (root, query, cb) -> (search == null || search.isEmpty())
                ? null
                : cb.like(cb.lower(root.get("name")), "%" + search.toLowerCase() + "%");
    }

    public static Specification<Product> searchByKeyword(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.trim().isEmpty())
                return null;
            String searchTerm = "%" + keyword.toLowerCase() + "%";
            // Join to productTypes for type name search
            Join<Object, Object> typesJoin = root.join("productTypes", JoinType.LEFT);
            return cb.or(
                    cb.like(cb.lower(root.get("name")), searchTerm),
                    cb.like(cb.lower(root.get("description")), searchTerm),
                    cb.like(cb.lower(root.get("productBrand").get("name")), searchTerm),
                    cb.like(cb.lower(root.get("productCategory").get("name")), searchTerm),
                    cb.like(cb.lower(typesJoin.get("name")), searchTerm));
        };
    }

    /**
     * Enhanced full-text search with multiple search terms
     * Searches for products containing ANY of the search terms (OR logic)
     * Can be used for more sophisticated keyword matching
     */
    public static Specification<Product> searchByKeywordAdvanced(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.trim().isEmpty())
                return null;

            String[] terms = keyword.trim().toLowerCase().split("\\s+");
            // 5 fields: name, description, brand, category, type
            var predicates = new ArrayList<Predicate>();
            Join<Object, Object> typesJoin = root.join("productTypes", JoinType.LEFT);

            for (String term : terms) {
                String searchTerm = "%" + term + "%";
                predicates.add(cb.like(cb.lower(root.get("name")), searchTerm));
                predicates.add(cb.like(cb.lower(root.get("description")), searchTerm));
                predicates.add(cb.like(cb.lower(root.get("productBrand").get("name")), searchTerm));
                predicates.add(cb.like(cb.lower(root.get("productCategory").get("name")), searchTerm));
                predicates.add(cb.like(cb.lower(typesJoin.get("name")), searchTerm));
            }

            return cb.or(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Search by product type name
     */
    public static Specification<Product> searchByType(String typeName) {
        return (root, query, cb) -> {
            if (typeName == null || typeName.isEmpty())
                return null;
            Join<Object, Object> typesJoin = root.join("productTypes");
            return cb.like(cb.lower(typesJoin.get("name")), "%" + typeName.toLowerCase() + "%");
        };
    }

    /**
     * Filter by minimum price
     */
    public static Specification<Product> priceGreaterThanOrEqual(Double minPrice) {
        return (root, query, cb) -> minPrice == null ? null
                : cb.greaterThanOrEqualTo(root.get("price"), minPrice);
    }

    /**
     * Filter by maximum price
     */
    public static Specification<Product> priceLessThanOrEqual(Double maxPrice) {
        return (root, query, cb) -> maxPrice == null ? null
                : cb.lessThanOrEqualTo(root.get("price"), maxPrice);
    }

    public static Specification<Product> isInStock(Boolean inStock) {
        return (root, query, cb) -> {
            if (inStock == null || !inStock)
                return null;
            return cb.greaterThan(root.get("quantity"), 0);
        };
    }

    /**
     * Filter by multiple brand IDs
     */
    public static Specification<Product> hasBrandIdIn(Collection<Long> brandIds) {
        return (root, query, cb) -> {
            if (brandIds == null || brandIds.isEmpty())
                return null;
            return root.get("productBrand").get("id").in(brandIds);
        };
    }

    /**
     * Filter by a set of product IDs.
     */
    public static Specification<Product> hasIdIn(Collection<Long> productIds) {
        return (root, query, cb) -> {
            if (productIds == null || productIds.isEmpty())
                return null;
            return root.get("id").in(productIds);
        };
    }

    /**
     * Weight filters operate on embedded `weight.grams` field
     */
    public static Specification<Product> weightGreaterThanOrEqual(Integer minGrams) {
        return (root, query, cb) -> minGrams == null ? null
                : cb.greaterThanOrEqualTo(root.get("weight").get("grams"), minGrams);
    }

    public static Specification<Product> weightLessThanOrEqual(Integer maxGrams) {
        return (root, query, cb) -> maxGrams == null ? null
                : cb.lessThanOrEqualTo(root.get("weight").get("grams"), maxGrams);
    }

    /**
     * Dimension filters compare any of length/width/height in millimeters.
     * Uses OR across dimensions so products with any dimension within the
     * range are returned.
     */
    public static Specification<Product> dimensionAnyGreaterThanOrEqual(Integer minMm) {
        return (root, query, cb) -> {
            if (minMm == null)
                return null;
            return cb.or(
                    cb.greaterThanOrEqualTo(root.get("dimensions").get("lengthMm"), minMm),
                    cb.greaterThanOrEqualTo(root.get("dimensions").get("widthMm"), minMm),
                    cb.greaterThanOrEqualTo(root.get("dimensions").get("heightMm"), minMm));
        };
    }

    public static Specification<Product> dimensionAnyLessThanOrEqual(Integer maxMm) {
        return (root, query, cb) -> {
            if (maxMm == null)
                return null;
            return cb.or(
                    cb.lessThanOrEqualTo(root.get("dimensions").get("lengthMm"), maxMm),
                    cb.lessThanOrEqualTo(root.get("dimensions").get("widthMm"), maxMm),
                    cb.lessThanOrEqualTo(root.get("dimensions").get("heightMm"), maxMm));
        };
    }

    /**
     * Filter by minimum rating
     */
    public static Specification<Product> ratingGreaterThanOrEqual(Double minRating) {
        return (root, query, cb) -> minRating == null ? null
                : cb.greaterThanOrEqualTo(root.get("rating"), minRating);
    }

    /**
     * Search with exact name match (higher priority than LIKE)
     */
    public static Specification<Product> searchByExactName(String name) {
        return (root, query, cb) -> (name == null || name.isEmpty()) ? null
                : cb.equal(cb.lower(root.get("name")), name.toLowerCase());
    }

    /**
     * Search with name starting with keyword (for autocomplete)
     */
    public static Specification<Product> searchByNameStarting(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isEmpty())
                return null;
            return cb.like(cb.lower(root.get("name")), keyword.toLowerCase() + "%");
        };
    }

    /**
     * Filter by multiple properties combined
     * Useful for combined filtering: name + price + rating + category
     */
    public static Specification<Product> searchWithMultipleTerms(String keyword, Long categoryId,
            Long brandId, Double minPrice,
            Double maxPrice, Double minRating) {
        return (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();

            if (keyword != null && !keyword.isEmpty()) {
                String searchTerm = "%" + keyword.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), searchTerm),
                        cb.like(cb.lower(root.get("description")), searchTerm)));
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("productCategory").get("id"), categoryId));
            }

            if (brandId != null) {
                predicates.add(cb.equal(root.get("productBrand").get("id"), brandId));
            }

            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }

            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            if (minRating != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("rating"), minRating));
            }

            return predicates.isEmpty() ? null
                    : cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}