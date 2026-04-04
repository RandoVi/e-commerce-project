package kood.eshop.product.search;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.search", name = "engine", havingValue = "database", matchIfMissing = true)
public class DatabaseOnlySearchEngine implements ProductSearchEngine {

    @Override
    public Optional<List<Long>> searchProductIds(String query) {
        return Optional.empty();
    }

    @Override
    public void indexProductById(Long productId) {
    }

    @Override
    public void deleteProductById(Long productId) {
    }
}
