package kood.eshop.product.search;

import java.util.List;
import java.util.Optional;

public interface ProductSearchEngine {

    Optional<List<Long>> searchProductIds(String query);

    void indexProductById(Long productId);

    void deleteProductById(Long productId);
}
