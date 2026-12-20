package com.codewalnut.searchhub.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PrefixBoundsEdgeCasesTest {

  @Test
  void emptyPrefixHasNoUpperBound() {
    assertThatThrownBy(() -> PrefixBounds.upperExclusive(""))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void emptyPrefixMatchesEverything() {
    assertThat(PrefixBounds.inRange("anything", "")).isTrue();
    assertThat(PrefixBounds.inRange("", "")).isTrue();
  }

  @Test
  void rangeIsHalfOpen() {
    assertThat(PrefixBounds.inRange("alpha", "alpha")).isTrue();
    assertThat(PrefixBounds.inRange("alpha drill", "alpha")).isTrue();
    assertThat(PrefixBounds.inRange("alphb", "alpha")).isFalse();
    assertThat(PrefixBounds.inRange("alph", "alpha")).isFalse();
    assertThat(PrefixBounds.inRange("beta", "alpha")).isFalse();
  }

  @Test
  void supplementaryCodePointsAreIncrementedAsWholeCharacters() {
    String emoji = new String(Character.toChars(0x1F600));
    String next = new String(Character.toChars(0x1F601));

    assertThat(PrefixBounds.upperExclusive("a" + emoji)).isEqualTo("a" + next);
    assertThat(PrefixBounds.inRange("a" + emoji + "b", "a" + emoji)).isTrue();
  }

  @Test
  void allMaxCodePointsHaveNoUpperBoundAndMatchEverythingAbove() {
    String max = new String(Character.toChars(Character.MAX_CODE_POINT));

    assertThat(PrefixBounds.upperExclusive(max)).isNull();
    assertThat(PrefixBounds.inRange(max + "x", max)).isTrue();
  }
}
