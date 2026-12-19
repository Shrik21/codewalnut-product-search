package com.codewalnut.searchhub.web;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codewalnut.searchhub.catalog.CatalogProperties;
import com.codewalnut.searchhub.search.ProductCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductSearchApiTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private ProductCatalog catalog;

  @Autowired private CatalogProperties properties;

  @Test
  void testProfileSeedsOnlyTheSevenFixtures() {
    org.assertj.core.api.Assertions.assertThat(properties.getGeneratedCount()).isZero();
    org.assertj.core.api.Assertions.assertThat(catalog.count()).isEqualTo(7);
  }

  @Test
  void trimmedAlphaToolsPrefixReturnsActiveFixturesInOrder() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("q", " ALPHA ").param("category", "TOOLS"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.items[*].id", contains("FIX-001", "FIX-002", "FIX-003")))
        .andExpect(jsonPath("$.items[0].name").value("Alpha Drill"))
        .andExpect(jsonPath("$.items[0].category").value("TOOLS"))
        .andExpect(jsonPath("$.items[0].priceCents").value(10000))
        .andExpect(jsonPath("$.items[1].name").value("Alpha Drill"))
        .andExpect(jsonPath("$.items[1].priceCents").value(12000))
        .andExpect(jsonPath("$.items[2].name").value("Alpha Driver"))
        .andExpect(jsonPath("$.items[2].priceCents").value(15000))
        .andExpect(jsonPath("$.items[0].nameKey").doesNotExist())
        .andExpect(jsonPath("$.items[0].active").doesNotExist())
        .andExpect(jsonPath("$.items[0]._id").doesNotExist())
        .andExpect(jsonPath("$.total").value(3))
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(20));
  }

  @Test
  void alphaWithoutCategoryIncludesNotebookAndExcludesHidden() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("q", "alpha"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[*].id", contains("FIX-001", "FIX-002", "FIX-003", "FIX-007")))
        .andExpect(jsonPath("$.total").value(4));
  }

  @Test
  void plusSignIsLiteralAndMatchesOnlyTheAdapter() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("q", "A+B"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].id").value("FIX-005"))
        .andExpect(jsonPath("$.items[0].name").value("A+B Adapter"))
        .andExpect(jsonPath("$.items[0].category").value("ELECTRONICS"))
        .andExpect(jsonPath("$.items[0].priceCents").value(2500))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.totalPages").value(1));
  }

  @Test
  void abPrefixDoesNotMatchThePlusAdapter() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("q", "ab"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[*].id", contains("FIX-006")))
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
  void otherRegexMetacharactersStayLiteralAndDoNotFail() throws Exception {
    for (String q : new String[] {"[", "(", ")", "+", "?", "\\", "^", "$", "{}"}) {
      mockMvc
          .perform(get("/api/products/search").param("q", q))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.total").value(0))
          .andExpect(jsonPath("$.totalPages").value(0));
    }
  }

  @Test
  void officeAlphaReturnsTheNotebook() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("category", "OFFICE").param("q", "alpha"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].id").value("FIX-007"))
        .andExpect(jsonPath("$.items[0].name").value("Alpha Notebook"))
        .andExpect(jsonPath("$.items[0].category").value("OFFICE"))
        .andExpect(jsonPath("$.items[0].priceCents").value(1250))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.totalPages").value(1));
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
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(2))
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
        .andExpect(jsonPath("$.page").value(1))
        .andExpect(jsonPath("$.size").value(2))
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
        .andExpect(jsonPath("$.size").value(2))
        .andExpect(jsonPath("$.total").value(3))
        .andExpect(jsonPath("$.totalPages").value(2));
  }

  @Test
  void defaultsReturnActiveProductsSortedByNameThenId() throws Exception {
    mockMvc
        .perform(get("/api/products/search"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                "$.items[*].id",
                contains("FIX-005", "FIX-006", "FIX-001", "FIX-002", "FIX-003", "FIX-007")))
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(20))
        .andExpect(jsonPath("$.total").value(6))
        .andExpect(jsonPath("$.totalPages").value(1));
  }

  @Test
  void pageOneThousandIsValidAndEmpty() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("page", "1000"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(0))
        .andExpect(jsonPath("$.page").value(1000))
        .andExpect(jsonPath("$.total").value(6))
        .andExpect(jsonPath("$.totalPages").value(1));
  }

  @Test
  void sizeBoundariesAreAccepted() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("size", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[0].id").value("FIX-005"))
        .andExpect(jsonPath("$.size").value(1))
        .andExpect(jsonPath("$.total").value(6))
        .andExpect(jsonPath("$.totalPages").value(6));

    mockMvc
        .perform(get("/api/products/search").param("size", "100"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.size").value(100))
        .andExpect(jsonPath("$.items.length()").value(6))
        .andExpect(jsonPath("$.totalPages").value(1));
  }

  @Test
  void noMatchesHaveZeroTotalPages() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("q", "no-such-product"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items.length()").value(0))
        .andExpect(jsonPath("$.total").value(0))
        .andExpect(jsonPath("$.totalPages").value(0));
  }

  @Test
  void queryOfEightyCharactersIsAcceptedAndEightyOneIsRejected() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("q", "a".repeat(80)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(0))
        .andExpect(jsonPath("$.totalPages").value(0));

    mockMvc
        .perform(get("/api/products/search").param("q", " " + "b".repeat(80) + " "))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/api/products/search").param("q", "c".repeat(81)))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("q must be at most 80 characters"));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "page|-1|page must be an integer between 0 and 1000",
        "page|1001|page must be an integer between 0 and 1000",
        "page|abc|page must be an integer between 0 and 1000",
        "page|1.5|page must be an integer between 0 and 1000",
        "size|0|size must be an integer between 1 and 100",
        "size|101|size must be an integer between 1 and 100",
        "size|-1|size must be an integer between 1 and 100",
        "size|nope|size must be an integer between 1 and 100",
        "category|TO|category must be one of TOOLS, OFFICE, ELECTRONICS",
        "category|tools|category must be one of TOOLS, OFFICE, ELECTRONICS",
        "category|ELECTRONIC|category must be one of TOOLS, OFFICE, ELECTRONICS"
      })
  void rejectsInvalidInput(String param, String value, String message) throws Exception {
    mockMvc
        .perform(get("/api/products/search").param(param, value))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.error").value("Bad Request"))
        .andExpect(jsonPath("$.message").value(message))
        .andExpect(jsonPath("$.errors[0]").value(message));
  }

  @Test
  void multipleInvalidParametersStayASingleBadRequest() throws Exception {
    mockMvc
        .perform(
            get("/api/products/search")
                .param("q", "q".repeat(81))
                .param("category", "TO")
                .param("page", "-1")
                .param("size", "0"))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message")
                .value(
                    "q must be at most 80 characters; category must be one of TOOLS, OFFICE, ELECTRONICS; page must be an integer between 0 and 1000; size must be an integer between 1 and 100"))
        .andExpect(jsonPath("$.errors.length()").value(4));
  }

  @Test
  void categoryWhitespaceIsTrimmed() throws Exception {
    mockMvc
        .perform(get("/api/products/search").param("category", " OFFICE ").param("q", "alpha"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[0].id").value("FIX-007"));
  }
}
