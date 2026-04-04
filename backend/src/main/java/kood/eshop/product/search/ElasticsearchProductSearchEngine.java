package kood.eshop.product.search;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductType;
import kood.eshop.product.repository.ProductRepository;

@Service
@ConditionalOnProperty(prefix = "app.search", name = "engine", havingValue = "elasticsearch")
public class ElasticsearchProductSearchEngine implements ProductSearchEngine {

    private final ElasticsearchOperations elasticsearchOperations;
    private final SearchProductRepository searchProductRepository;
    private final ProductRepository productRepository;

    public ElasticsearchProductSearchEngine(ElasticsearchOperations elasticsearchOperations,
            SearchProductRepository searchProductRepository,
            ProductRepository productRepository) {
        this.elasticsearchOperations = elasticsearchOperations;
        this.searchProductRepository = searchProductRepository;
        this.productRepository = productRepository;
    }

    @Override
    public Optional<List<Long>> searchProductIds(String query) {
        if (query == null || query.isBlank()) {
            return Optional.of(Collections.emptyList());
        }

        try {
            ensureIndexPopulated();

            Query multiMatch = Query.of(q -> q.multiMatch(m -> m
                    .query(query)
                    .operator(Operator.Or)
                    .fields("name^4", "brandName^3", "categoryName^2", "typeNames^2", "description")
                    .fuzziness("AUTO")));

            NativeQuery nativeQuery = NativeQuery.builder()
                    .withQuery(multiMatch)
                    .withPageable(PageRequest.of(0, 2000))
                    .build();

            SearchHits<SearchProductDocument> hits = elasticsearchOperations.search(nativeQuery,
                    SearchProductDocument.class);

            List<Long> ids = new ArrayList<>();
            for (SearchHit<SearchProductDocument> hit : hits) {
                if (hit.getContent() != null && hit.getContent().getId() != null) {
                    ids.add(hit.getContent().getId());
                }
            }

            return Optional.of(ids);
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void indexProductById(Long productId) {
        if (productId == null) {
            return;
        }

        productRepository.findByIdWithAllDetails(productId)
                .ifPresentOrElse(product -> searchProductRepository.save(toDocument(product)),
                        () -> searchProductRepository.deleteById(productId));
    }

    @Override
    public void deleteProductById(Long productId) {
        if (productId == null) {
            return;
        }
        try {
            searchProductRepository.deleteById(productId);
        } catch (Exception ignored) {
        }
    }

    @Transactional(readOnly = true)
    protected void ensureIndexPopulated() {
        try {
            if (searchProductRepository.count() > 0) {
                return;
            }
            List<Product> products = productRepository.findAllWithDetails();
            if (products.isEmpty()) {
                return;
            }
            List<SearchProductDocument> docs = products.stream().map(this::toDocument).toList();
            searchProductRepository.saveAll(docs);
        } catch (Exception ignored) {
        }
    }

    private SearchProductDocument toDocument(Product product) {
        List<String> typeNames = (product.getProductTypes() == null)
                ? List.of()
                : product.getProductTypes().stream().map(ProductType::getName).toList();

        return new SearchProductDocument(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getProductBrand() != null ? product.getProductBrand().getName() : null,
                product.getProductCategory() != null ? product.getProductCategory().getName() : null,
                typeNames);
    }
}
