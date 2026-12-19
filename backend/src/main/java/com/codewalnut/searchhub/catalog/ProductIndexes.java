package com.codewalnut.searchhub.catalog;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

public final class ProductIndexes {

  public static final String ACTIVE_NAME_ID = "{'active': 1, 'nameKey': 1, '_id': 1}";
  public static final String ACTIVE_NAME_ID_NAME = "products_active_nameKey_id";

  public static final String ACTIVE_CATEGORY_NAME_ID =
      "{'active': 1, 'category': 1, 'nameKey': 1, '_id': 1}";
  public static final String ACTIVE_CATEGORY_NAME_ID_NAME = "products_active_category_nameKey_id";

  private ProductIndexes() {}

  public static List<Index> all() {
    return List.of(activeNameKeyId(), activeCategoryNameKeyId());
  }

  public static Index activeNameKeyId() {
    return new Index()
        .on("active", Sort.Direction.ASC)
        .on("nameKey", Sort.Direction.ASC)
        .on("_id", Sort.Direction.ASC)
        .named(ACTIVE_NAME_ID_NAME);
  }

  public static Index activeCategoryNameKeyId() {
    return new Index()
        .on("active", Sort.Direction.ASC)
        .on("category", Sort.Direction.ASC)
        .on("nameKey", Sort.Direction.ASC)
        .on("_id", Sort.Direction.ASC)
        .named(ACTIVE_CATEGORY_NAME_ID_NAME);
  }

  public static void ensure(MongoTemplate mongoTemplate) {
    var operations = mongoTemplate.indexOps(Product.class);
    for (Index index : all()) {
      operations.ensureIndex(index);
    }
  }
}
