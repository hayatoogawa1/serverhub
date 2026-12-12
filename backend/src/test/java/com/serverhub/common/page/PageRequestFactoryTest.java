package com.serverhub.common.page;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PageRequestFactoryTest {

  @Test
  @DisplayName("許可されたページサイズはそのまま使う")
  void allowedSizeIsUsedAsIs() {
    PageRequest result = PageRequestFactory.create(2, 50);

    assertThat(result.page()).isEqualTo(2);
    assertThat(result.size()).isEqualTo(50);
  }

  @Test
  @DisplayName("許可されていないページサイズはデフォルト値にする")
  void disallowedSizeFallsBackToDefault() {
    PageRequest result = PageRequestFactory.create(0, 999);

    assertThat(result.size()).isEqualTo(20);
  }

  @Test
  @DisplayName("ページサイズ未指定（null）はデフォルト値にする")
  void nullSizeFallsBackToDefault() {
    PageRequest result = PageRequestFactory.create(0, null);

    assertThat(result.size()).isEqualTo(20);
  }
}
