package com.serverhub;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * アプリケーションコンテキストが起動し、実 PostgreSQL に対して Flyway・Doma の 自動構成まで含めて配線が成立することを確認する。
 *
 * <p>Testcontainers で PostgreSQL を起動するため、実行にはローカルの Docker が必要 （Docker Desktop の WSL 統合 or CI の
 * Docker）。
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ServerHubApplicationTests {

  @Test
  @DisplayName("アプリケーションコンテキストが実 DB に対して起動できる")
  void contextLoads() {
    // コンテキストが起動すれば成功。
  }
}
