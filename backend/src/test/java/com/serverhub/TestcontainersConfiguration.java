package com.serverhub;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * 結合テスト用の PostgreSQL コンテナを Spring の Bean として定義する。
 *
 * <p>コンテナの起動・停止を Spring コンテキストのライフサイクルに任せることで、 同じ構成のテストクラス間でコンテキスト（とコンテナ）がキャッシュ・共有される。
 * {@code @Container} の static フィールドで定義するとテストクラスごとに起動・停止され、
 * キャッシュ済みコンテキストが停止済みコンテナの古いポートを参照してしまうため、この方式を採る。
 *
 * <p>利用側は {@code @Import(TestcontainersConfiguration.class)} を付ける。実行にはローカルの Docker が必要。
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgresContainer() {
    return new PostgreSQLContainer("postgres:16-alpine");
  }
}
