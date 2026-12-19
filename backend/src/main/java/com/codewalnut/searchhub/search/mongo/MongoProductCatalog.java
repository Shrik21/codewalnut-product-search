package com.codewalnut.searchhub.search.mongo;

import com.codewalnut.searchhub.catalog.Product;
import com.codewalnut.searchhub.search.PageMath;
import com.codewalnut.searchhub.search.ProductCatalog;
import com.codewalnut.searchhub.search.ProductFilter;
import com.codewalnut.searchhub.search.ProductPage;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class MongoProductCatalog implements ProductCatalog {

  private static final int INSERT_BATCH = 1_000;

  private final MongoTemplate mongoTemplate;

  public MongoProductCatalog(MongoTemplate mongoTemplate) {
    this.mongoTemplate = mongoTemplate;
  }

  @Override
  public ProductPage find(ProductFilter filter, int page, int size) {
    long total = mongoTemplate.count(MongoProductQuery.filter(filter), Product.class);
    List<Product> items = mongoTemplate.find(MongoProductQuery.page(filter, page, size), Product.class);
    return new ProductPage(items, page, size, total, PageMath.totalPages(total, size));
  }

  @Override
  public void saveAll(List<Product> products) {
    for (int start = 0; start < products.size(); start += INSERT_BATCH) {
      int end = Math.min(start + INSERT_BATCH, products.size());
      mongoTemplate.insert(products.subList(start, end), Product.class);
    }
  }

  @Override
  public long count() {
    return mongoTemplate.count(new Query(), Product.class);
  }
}
