package com.codewalnut.searchhub.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.codewalnut.searchhub.catalog.ProductFixtures;
import com.codewalnut.searchhub.catalog.SampleProductGenerator;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PrefixBoundsTest {

  @Test
  void upperBoundIncrementsTheLastCharacter() {
    assertThat(PrefixBounds.upperExclusive("alpha")).isEqualTo("alphb");
    assertThat(PrefixBounds.upperExclusive("a+b")).isEqualTo("a+c");
    assertThat(PrefixBounds.upperExclusive(".*")).isEqualTo(".+");
  }

  @Test
  void upperBoundCarriesPastMaxCodePoint() {
    String prefix = "ab" + new String(Character.toChars(Character.MAX_CODE_POINT));
    assertThat(PrefixBounds.upperExclusive(prefix)).isEqualTo("ac");
  }

  @Test
  void rangeMatchesStringStartsWithForLiteralPrefixes() {
    List<String> values = new ArrayList<>();
    ProductFixtures.all().forEach(product -> values.add(product.getNameKey()));
    SampleProductGenerator.generate(30).forEach(product -> values.add(product.getNameKey()));
    values.add("");
    List<String> prefixes =
        List.of(
            "",
            "a",
            "alpha",
            "alpha drill",
            "a+",
            "a+b",
            "a+b ",
            "ab",
            ".*",
            "[a]",
            "(",
            ")",
            "+",
            "?",
            "\\",
            "^",
            "$",
            "{",
            "z",
            "alph",
            "alpha ",
            ".",
            ".*drill");
    for (String value : values) {
      for (String prefix : prefixes) {
        assertThat(PrefixBounds.inRange(value, prefix))
            .as("value '%s' prefix '%s'", value, prefix)
            .isEqualTo(prefix.isEmpty() || value.startsWith(prefix));
      }
    }
  }
}
