package kood.eshop.product.search;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface SearchProductRepository extends ElasticsearchRepository<SearchProductDocument, Long> {
}
