package com.codewalnut.searchhub.catalog;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "catalog")
public class CatalogProperties {

  private int generatedCount = 200;

  public int getGeneratedCount() {
    return generatedCount;
  }

  public void setGeneratedCount(int generatedCount) {
    this.generatedCount = generatedCount;
  }
}
