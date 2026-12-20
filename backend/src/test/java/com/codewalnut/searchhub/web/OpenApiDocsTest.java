package com.codewalnut.searchhub.web;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiDocsTest {

  private static final String SEARCH = "$.paths['/api/products/search'].get";

  @Autowired private MockMvc mockMvc;

  @Test
  void publishesTheApiTitleAndOnlyTheSearchEndpoint() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.info.title").value("SearchHub API"))
        .andExpect(jsonPath("$.paths.*", org.hamcrest.Matchers.hasSize(1)))
        .andExpect(jsonPath(SEARCH + ".summary").value("Search products"));
  }

  @Test
  void documentsEverySearchParameterWithItsLimits() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(jsonPath(SEARCH + ".parameters[*].name", containsInAnyOrder("q", "category", "page", "size")))
        .andExpect(jsonPath(SEARCH + ".parameters[?(@.name=='q')].schema.maxLength", hasItem(80)))
        .andExpect(jsonPath(SEARCH + ".parameters[?(@.name=='page')].schema.maximum", hasItem(1000)))
        .andExpect(jsonPath(SEARCH + ".parameters[?(@.name=='size')].schema.default", hasItem(20)))
        .andExpect(jsonPath(SEARCH + ".parameters[?(@.name=='size')].schema.maximum", hasItem(100)))
        .andExpect(
            jsonPath(
                SEARCH + ".parameters[?(@.name=='category')].schema.enum[*]",
                containsInAnyOrder("TOOLS", "OFFICE", "ELECTRONICS")));
  }

  @Test
  void documentsSuccessAndBadRequestResponses() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(jsonPath(SEARCH + ".responses['200']").exists())
        .andExpect(jsonPath(SEARCH + ".responses['400']").exists())
        .andExpect(jsonPath("$.components.schemas.SearchResponse.properties.totalPages").exists())
        .andExpect(jsonPath("$.components.schemas.SearchHit.properties.priceCents").exists())
        .andExpect(jsonPath("$.components.schemas.SearchHit.properties.nameKey").doesNotExist())
        .andExpect(jsonPath("$.components.schemas.ApiError.properties.message").exists());
  }

  @Test
  void servesTheSwaggerUi() throws Exception {
    mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
  }
}
