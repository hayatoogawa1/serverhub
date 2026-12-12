package com.serverhub.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.serverhub.common.error.ErrorCode;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * ログイン〜認証状態確認〜ログアウトの一連の流れを実 DB（Testcontainers）に対して確認する （詳細設計 02-auth / 04-security、Flyway
 * V2__seed_admin_user.sql のシードユーザーを使用）。
 *
 * <p>実行にはローカルの Docker が必要（{@link com.serverhub.ServerHubApplicationTests} と同様）。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AuthIntegrationTest {

  @Container @ServiceConnection
  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

  @Autowired private MockMvc mockMvc;

  private Cookie fetchCsrfCookie() throws Exception {
    MvcResult result = mockMvc.perform(get("/api/v1/auth/me")).andReturn();
    Cookie csrfCookie = result.getResponse().getCookie("XSRF-TOKEN");
    assertThat(csrfCookie)
        .as("XSRF-TOKEN cookie should be issued eagerly (CsrfCookieFilter)")
        .isNotNull();
    return csrfCookie;
  }

  @Test
  @DisplayName("未ログインで /auth/me を呼ぶと 401")
  void unauthenticatedMeReturns401() throws Exception {
    mockMvc
        .perform(get("/api/v1/auth/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(ErrorCode.AUTH_REQUIRED));
  }

  @Test
  @DisplayName("正しい認証情報でログインでき、その後 /auth/me でユーザー情報を取得できる")
  void loginWithValidCredentialsThenMeSucceeds() throws Exception {
    Cookie csrfCookie = fetchCsrfCookie();

    MvcResult loginResult =
        mockMvc
            .perform(
                post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"admin@serverhub.local\",\"password\":\"password\"}")
                    .cookie(csrfCookie)
                    .header("X-XSRF-TOKEN", csrfCookie.getValue()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("admin@serverhub.local"))
            .andExpect(jsonPath("$.displayName").value("デモ管理者"))
            .andReturn();

    // MockMvc は実サーブレットコンテナを持たないため JSESSIONID Cookie は発行されない。
    // 同一セッションを引き継ぐには MockHttpSession をそのまま次のリクエストへ渡す
    // （MockMvc でセッションを跨ぐ標準的な方法。当初 Cookie 経由で試みたが機能しなかった）。
    MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
    assertThat(session).as("login should establish a session").isNotNull();

    mockMvc
        .perform(get("/api/v1/auth/me").session(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value("admin@serverhub.local"));
  }

  @Test
  @DisplayName("パスワード誤りは 401 で、失敗理由を明かさない")
  void loginWithWrongPasswordReturns401WithoutRevealingReason() throws Exception {
    Cookie csrfCookie = fetchCsrfCookie();

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@serverhub.local\",\"password\":\"wrong-password\"}")
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfCookie.getValue()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(ErrorCode.AUTH_BAD_CREDENTIALS));
  }

  @Test
  @DisplayName("存在しないメールアドレスは、パスワード誤りと同じ 401 を返す")
  void loginWithUnknownEmailReturns401WithSameMessageAsWrongPassword() throws Exception {
    Cookie csrfCookie = fetchCsrfCookie();

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@serverhub.local\",\"password\":\"password\"}")
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfCookie.getValue()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(ErrorCode.AUTH_BAD_CREDENTIALS));
  }

  @Test
  @DisplayName("パスワード未入力のログインは 400")
  void loginWithMissingPasswordReturns400() throws Exception {
    Cookie csrfCookie = fetchCsrfCookie();

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@serverhub.local\"}")
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfCookie.getValue()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_ERROR));
  }

  @Test
  @DisplayName("CSRF トークンなしのログインは 403")
  void loginWithoutCsrfTokenIsForbidden() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@serverhub.local\",\"password\":\"password\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  @DisplayName("ログアウトでセッションが無効になり、以後 /auth/me は 401")
  void logoutInvalidatesSession() throws Exception {
    Cookie csrfCookie = fetchCsrfCookie();
    MvcResult loginResult =
        mockMvc
            .perform(
                post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"admin@serverhub.local\",\"password\":\"password\"}")
                    .cookie(csrfCookie)
                    .header("X-XSRF-TOKEN", csrfCookie.getValue()))
            .andExpect(status().isOk())
            .andReturn();
    MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
    assertThat(session).as("login should establish a session").isNotNull();

    mockMvc
        .perform(
            post("/api/v1/auth/logout")
                .session(session)
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfCookie.getValue()))
        .andExpect(status().isNoContent());

    mockMvc.perform(get("/api/v1/auth/me").session(session)).andExpect(status().isUnauthorized());
  }
}
