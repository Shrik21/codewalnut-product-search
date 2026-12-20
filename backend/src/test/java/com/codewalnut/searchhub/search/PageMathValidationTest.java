package com.codewalnut.searchhub.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PageMathValidationTest {

  @ParameterizedTest
  @CsvSource({"1,1,1", "20,20,1", "21,20,2", "40,20,2", "41,20,3", "3,2,2", "50007,100,501"})
  void totalPagesIsCeilOfTotalOverSize(long total, int size, int expected) {
    assertThat(PageMath.totalPages(total, size)).isEqualTo(expected);
  }

  @Test
  void rejectsNegativeTotals() {
    assertThatThrownBy(() -> PageMath.totalPages(-1, 20))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsSizesBelowOne() {
    assertThatThrownBy(() -> PageMath.totalPages(10, 0)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> PageMath.totalPages(10, -3)).isInstanceOf(IllegalArgumentException.class);
  }
}
