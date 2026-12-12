package com.serverhub.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ApiLogoutSuccessHandlerTest {

  private final ApiLogoutSuccessHandler handler = new ApiLogoutSuccessHandler();

  @Test
  @DisplayName("ログアウト成功時は 204 No Content を返す")
  void respondsWithNoContent() {
    MockHttpServletResponse response = new MockHttpServletResponse();

    handler.onLogoutSuccess(new MockHttpServletRequest(), response, null);

    assertThat(response.getStatus()).isEqualTo(204);
    assertThat(response.getContentAsByteArray()).isEmpty();
  }
}
