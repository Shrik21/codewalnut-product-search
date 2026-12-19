package com.codewalnut.searchhub.search.mongo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codewalnut.searchhub.catalog.Product;
import com.codewalnut.searchhub.catalog.ProductIndexes;
import com.codewalnut.searchhub.search.ProductCatalog;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = "catalog.generated-count=0")
class MongoProductSearchIntegrationTest {

  @Container
  @ServiceConnection
  static final MongoDBContainer MONGO =
      new MongoDBContainer(DockerImageName.parse("mongo:7"));

  @Autowired private MockMvc mockMvc;

  @Autowired private ProductCatalog catalog;

  @Autowired private MongoTemplate mongoTemplate;

  @Test
  void seedsOnlyTheSevenFixturesIntoMongo() {
    assertThat(catalog).isInstanceOf(MongoProductCatalog.class);
    assertThat(catalog.count()).isEqualTo(7);
    assertThat(mongoTemplate.getCollectionName(Product.class)).isEqualTo("products");
    assertThat(
            mongoTemplate.count(
                new org.springframework.data.mongodb.core.query.Query(), Product.class))
        .isEqualTo(7);
  }

  @Test
  void bothCompoundIndexesExist() {
    List<Document> indexes =
        mongoTemplate.getCollection("products").listIndexes().into(new ArrayList<>());
    assertThat(indexes)
        .extracting(index -> index.getString("name"))
        .contains(
            ProductIndexes.ACTIVE_NAME_ID_NAME, ProductIndexes.ACTIVE_CATEGORY_NAME_ID_NAME);

    Document nameIndex = indexNamed(indexes, ProductIndexes.ACTIVE_NAME_ID_NAME);
    Document categoryIndex = indexNamed(indexes, ProductIndexes.ACTIVE_CATEGORY_NAME_ID_NAME);
    assertThat(nameIndex.get("key", Document.class).keySet())
        .containsExactly("active", "nameKey", "_id");
    assertThat(categoryIndex.get("key", Document.class).keySet())
        .containsExactly("active", "category", "nameKey", "_id");
  }

  @Test
  void trimmedAlphaToolsPrefixReturnsActiveFixturesInOrder() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("q", " ALPHA ").param("category", "TOOLS"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.items[*].id", contains("FIX-001", "FIX-002", "FIX-003")))
        .andExpect(jsonPath("$.items[0].name").value("Alpha Drill"))
        .andExpect(jsonPath("$.items[0].priceCents").value(10000))
        .andExpect(jsonPath("$.items[1].name").value("Alpha Drill"))
        .andExpect(jsonPath("$.items[1].priceCents").value(12000))
        .andExpect(jsonPath("$.items[2].name").value("Alpha Driver"))
        .andExpect(jsonPath("$.items[2].priceCents").value(15000))
        .andExpect(jsonPath("$.items[0].nameKey").doesNotExist())
        .andExpect(jsonPath("$.items[0].active").doesNotExist())
        .andExpect(jsonPath("$.total").value(3))
        .andExpect(jsonPath("$.totalPages").value(1));
  }

  @Test
  void plusSignIsLiteralAndMatchesOnlyTheAdapter() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("q", "A+B"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].id").value("FIX-005"))
        .andExpect(jsonPath("$.items[0].name").value("A+B Adapter"))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void dotStarMatchesNothing() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("q", ".*"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(0))
        .andExpect(jsonPath("$.total").value(0))
        .andExpect(jsonPath("$.totalPages").value(0));
  }

  @Test
  void officeAlphaReturnsTheNotebook() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("category", "OFFICE").param("q", "alpha"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].id").value("FIX-007"))
        .andExpect(jsonPath("$.items[0].name").value("Alpha Notebook"))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void toolsAlphaPagesOfTwo() throws Exception {
    mockMvc
        .perform(
            get("/api/products/search")
                .param("q", "alpha")
                .param("category", "TOOLS")
                .param("size", "2")
                .param("page", "0"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[*].id", contains("FIX-001", "FIX-002")))
        .andExpect(jsonPath("$.total").value(3))
        .andExpect(jsonPath("$.totalPages").value(2));

    mockMvc
        .perform(
            get("/api/products/search")
                .param("q", "alpha")
                .param("category", "TOOLS")
                .param("size", "2")
                .param("page", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[*].id", contains("FIX-003")))
        .andExpect(jsonPath("$.total").value(3))
        .andExpect(jsonPath("$.totalPages").value(2));

    mockMvc
        .perform(
            get("/api/products/search")
                .param("q", "alpha")
                .param("category", "TOOLS")
                .param("size", "2")
                .param("page", "2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(0))
        .andExpect(jsonPath("$.page").value(2))
        .andExpect(jsonPath("$.total").value(3))
        .andExpect(jsonPath("$.totalPages").value(2));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "category|TO|category must be one of TOOLS, OFFICE, ELECTRONICS",
        "page|-1|page must be an integer between 0 and 1000",
        "page|1001|page must be an integer between 0 and 1000",
        "size|0|size must be an integer between 1 and 100",
        "size|101|size must be an integer between 1 and 100",
        "size|nope|size must be an integer between 1 and 100"
      })
  void rejectsInvalidInput(String param, String value, String message) throws Exception {
    mockMvc
        .perform(get("/api/products/search").param(param, value))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value(message));
  }

  @Test
  void rejectsQueryLongerThanEightyCharacters() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("q", "c".repeat(81)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("q must be at most 80 characters"));
  }

  private static Document indexNamed(List<Document> indexes, String name) {
    return indexes.stream()
        .filter(index -> name.equals(index.getString("name")))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing index " + name));
  }
}
