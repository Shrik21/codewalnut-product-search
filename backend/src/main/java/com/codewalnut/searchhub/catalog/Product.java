package com.codewalnut.searchhub.catalog;

import java.util.Locale;
import java.util.Objects;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "products")
@CompoundIndexes({
  @CompoundIndex(name = ProductIndexes.ACTIVE_NAME_ID_NAME, def = ProductIndexes.ACTIVE_NAME_ID),
  @CompoundIndex(
      name = ProductIndexes.ACTIVE_CATEGORY_NAME_ID_NAME,
      def = ProductIndexes.ACTIVE_CATEGORY_NAME_ID)
})
public class Product {

  @Id
  private String id;

  private String name;

  private String nameKey;

  private Category category;

  private int priceCents;

  private boolean active;

  public Product() {}

  public static Product create(
      String id, String name, Category category, int priceCents, boolean active) {
    Product product = new Product();
    product.id = Objects.requireNonNull(id, "id");
    product.name = Objects.requireNonNull(name, "name");
    product.nameKey = name.toLowerCase(Locale.ROOT);
    product.category = Objects.requireNonNull(category, "category");
    product.priceCents = priceCents;
    product.active = active;
    return product;
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getNameKey() {
    return nameKey;
  }

  public Category getCategory() {
    return category;
  }

  public int getPriceCents() {
    return priceCents;
  }

  public boolean isActive() {
    return active;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof Product product)) {
      return false;
    }
    return priceCents == product.priceCents
        && active == product.active
        && Objects.equals(id, product.id)
        && Objects.equals(name, product.name)
        && Objects.equals(nameKey, product.nameKey)
        && category == product.category;
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, nameKey, category, priceCents, active);
  }

  @Override
  public String toString() {
    return "Product{id="
        + id
        + ", name="
        + name
        + ", category="
        + category
        + ", priceCents="
        + priceCents
        + ", active="
        + active
        + "}";
  }
}
