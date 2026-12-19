package com.codewalnut.searchhub.catalog;

import com.codewalnut.searchhub.search.ProductCatalog;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

@Component
public class CatalogSeeder implements InitializingBean {

  private static final Logger log = LoggerFactory.getLogger(CatalogSeeder.class);

  private final ProductCatalog catalog;
  private final CatalogProperties properties;
  private final ObjectProvider<MongoTemplate> mongoTemplate;

  public CatalogSeeder(
      ProductCatalog catalog,
      CatalogProperties properties,
      ObjectProvider<MongoTemplate> mongoTemplate) {
    this.catalog = catalog;
    this.properties = properties;
    this.mongoTemplate = mongoTemplate;
  }

  @Override
  public void afterPropertiesSet() {
    mongoTemplate.ifAvailable(ProductIndexes::ensure);
    int generatedCount = properties.getGeneratedCount();
    if (generatedCount < 0) {
      throw new IllegalStateException("catalog.generated-count must be greater than or equal to 0");
    }
    long expected = (long) ProductFixtures.all().size() + generatedCount;
    long existing = catalog.count();
    if (existing == expected) {
      log.info("Catalog already contains {} products", existing);
      return;
    }
    if (existing > 0) {
      log.warn(
          "Catalog contains {} products but {} were expected. Drop the database to reseed.",
          existing,
          expected);
      return;
    }
    List<Product> products = new ArrayList<>(ProductFixtures.all());
    products.addAll(SampleProductGenerator.generate(generatedCount));
    catalog.saveAll(products);
    log.info(
        "Seeded {} products ({} fixtures + {} generated)",
        products.size(),
        ProductFixtures.all().size(),
        generatedCount);
  }
}
