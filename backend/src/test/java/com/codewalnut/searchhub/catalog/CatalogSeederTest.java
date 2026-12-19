package com.codewalnut.searchhub.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.codewalnut.searchhub.search.memory.InMemoryProductCatalog;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.MongoTemplate;

class CatalogSeederTest {

  @Test
  void seedsFixturesAndGeneratedProductsOnce() {
    InMemoryProductCatalog catalog = new InMemoryProductCatalog();
    CatalogProperties properties = new CatalogProperties();
    properties.setGeneratedCount(3);
    CatalogSeeder seeder = seeder(catalog, properties);

    seeder.afterPropertiesSet();
    assertThat(catalog.count()).isEqualTo(10);

    seeder.afterPropertiesSet();
    assertThat(catalog.count()).isEqualTo(10);
  }

  @Test
  void doesNotAppendWhenTheExistingCountDiffers() {
    InMemoryProductCatalog catalog = new InMemoryProductCatalog();
    catalog.saveAll(ProductFixtures.all());
    CatalogProperties properties = new CatalogProperties();
    properties.setGeneratedCount(3);

    seeder(catalog, properties).afterPropertiesSet();

    assertThat(catalog.count()).isEqualTo(7);
  }

  @SuppressWarnings("unchecked")
  private static CatalogSeeder seeder(InMemoryProductCatalog catalog, CatalogProperties properties) {
    ObjectProvider<MongoTemplate> mongo = mock(ObjectProvider.class);
    return new CatalogSeeder(catalog, properties, mongo);
  }
}
