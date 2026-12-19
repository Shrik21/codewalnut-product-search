package com.codewalnut.searchhub.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PageMathTest {

  @Test
  void totalPagesIsZeroWhenNothingMatches() {
    assertThat(PageMath.totalPages(0, 20)).isZero();
  }

  @Test
  void totalPagesRoundsUp() {
    assertThat(PageMath.totalPages(3, 2)).isEqualTo(2);
    assertThat(PageMath.totalPages(2, 2)).isEqualTo(1);
    assertThat(PageMath.totalPages(1, 20)).isEqualTo(1);
    assertThat(PageMath.totalPages(40, 20)).isEqualTo(2);
    assertThat(PageMath.totalPages(6, 20)).isEqualTo(1);
  }
}
