package com.codewalnut.searchhub;

import com.codewalnut.searchhub.catalog.CatalogProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(CatalogProperties.class)
public class SearchHubApplication {

  public static void main(String[] args) {
    SpringApplication.run(SearchHubApplication.class, args);
  }
}
