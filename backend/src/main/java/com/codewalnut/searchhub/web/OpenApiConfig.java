package com.codewalnut.searchhub.web;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI searchHubOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("SearchHub API")
                .version("1.0.0")
                .description(
                    "Catalog product search. Prefix match on the product name, optional category"
                        + " filter, server-side pagination. Only active products are returned."));
  }
}
