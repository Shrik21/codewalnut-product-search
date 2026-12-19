package com.codewalnut.searchhub.search.mongo;

import com.codewalnut.searchhub.search.ProductFilter;
import com.codewalnut.searchhub.search.PrefixBounds;
import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.BasicQuery;
import org.springframework.data.mongodb.core.query.Query;

public final class MongoProductQuery {

  static final Sort SORT = Sort.by(Sort.Order.asc("nameKey"), Sort.Order.asc("_id"));

  private MongoProductQuery() {}

  public static Query filter(ProductFilter filter) {
    Document document = new Document("active", true);
    if (filter.category() != null) {
      document.append("category", filter.category().name());
    }
    if (!filter.prefix().isEmpty()) {
      // Range bounds keep the prefix literal (no user regex) and usable by the nameKey index.
      Document range = new Document("$gte", filter.prefix());
      String upper = PrefixBounds.upperExclusive(filter.prefix());
      if (upper != null) {
        range.append("$lt", upper);
      }
      document.append("nameKey", range);
    }
    return new BasicQuery(document);
  }

  public static Query page(ProductFilter filter, int page, int size) {
    Query query = filter(filter);
    query.with(SORT);
    query.skip((long) page * (long) size);
    query.limit(size);
    return query;
  }
}
