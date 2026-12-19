package com.codewalnut.searchhub.search.mongo;

import static org.assertj.core.api.Assertions.assertThat;

import com.codewalnut.searchhub.catalog.Category;
import com.codewalnut.searchhub.catalog.Product;
import com.codewalnut.searchhub.catalog.ProductIndexes;
import com.codewalnut.searchhub.search.ProductFilter;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.Query;

class MongoProductQueryTest {

  @Test
  void prefixIsALiteralRangeWithoutRegex() {
    Document query = MongoProductQuery.filter(new ProductFilter(null, "a+b")).getQueryObject();

    assertThat(query.get("active")).isEqualTo(true);
    assertThat(query.containsKey("category")).isFalse();
    Document range = query.get("nameKey", Document.class);
    assertThat(range.getString("$gte")).isEqualTo("a+b");
    assertThat(range.getString("$lt")).isEqualTo("a+c");
    assertThat(range.keySet()).containsExactlyInAnyOrder("$gte", "$lt");
    assertThat(query.toString()).doesNotContain("regex");
  }

  @Test
  void dotStarStaysLiteral() {
    Document range =
        MongoProductQuery.filter(new ProductFilter(null, ".*"))
            .getQueryObject()
            .get("nameKey", Document.class);
    assertThat(range.getString("$gte")).isEqualTo(".*");
    assertThat(range.getString("$lt")).isEqualTo(".+");
  }

  @Test
  void blankPrefixOmitsNameKeyAndCategoryIsExact() {
    Document query =
        MongoProductQuery.filter(new ProductFilter(Category.OFFICE, "")).getQueryObject();
    assertThat(query.getString("category")).isEqualTo("OFFICE");
    assertThat(query.get("active")).isEqualTo(true);
    assertThat(query.containsKey("nameKey")).isFalse();
  }

  @Test
  void pageQuerySortsAndSkipsWithoutChangingTheFilter() {
    ProductFilter filter = new ProductFilter(Category.TOOLS, "alpha");
    Query paged = MongoProductQuery.page(filter, 1, 2);
    Query counted = MongoProductQuery.filter(filter);

    assertThat(new ArrayList<>(paged.getSortObject().keySet())).containsExactly("nameKey", "_id");
    assertThat(paged.getSortObject().get("nameKey")).isEqualTo(1);
    assertThat(paged.getSortObject().get("_id")).isEqualTo(1);
    assertThat(paged.getSkip()).isEqualTo(2L);
    assertThat(paged.getLimit()).isEqualTo(2);
    assertThat(counted.getSkip()).isZero();
    assertThat(counted.getLimit()).isZero();
    assertThat(counted.getQueryObject()).isEqualTo(paged.getQueryObject());
  }

  @Test
  void compoundIndexesMatchTheRequiredKeyOrder() {
    List<Index> indexes = ProductIndexes.all();
    assertThat(keyOrder(indexes.get(0))).containsExactly("active", "nameKey", "_id");
    assertThat(keyOrder(indexes.get(1))).containsExactly("active", "category", "nameKey", "_id");
    assertThat(indexes.get(0).getIndexOptions().getString("name"))
        .isEqualTo(ProductIndexes.ACTIVE_NAME_ID_NAME);
    assertThat(indexes.get(1).getIndexOptions().getString("name"))
        .isEqualTo(ProductIndexes.ACTIVE_CATEGORY_NAME_ID_NAME);

    CompoundIndex[] annotations = Product.class.getAnnotation(CompoundIndexes.class).value();
    assertThat(annotations)
        .extracting(CompoundIndex::def)
        .containsExactly(ProductIndexes.ACTIVE_NAME_ID, ProductIndexes.ACTIVE_CATEGORY_NAME_ID);
    assertThat(ProductIndexes.ACTIVE_NAME_ID).isEqualTo("{'active': 1, 'nameKey': 1, '_id': 1}");
    assertThat(ProductIndexes.ACTIVE_CATEGORY_NAME_ID)
        .isEqualTo("{'active': 1, 'category': 1, 'nameKey': 1, '_id': 1}");
  }

  private static List<String> keyOrder(Index index) {
    return new ArrayList<>(index.getIndexKeys().keySet());
  }
}
