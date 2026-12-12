package com.serverhub.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HostnameValidationTest {

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  record Target(@Hostname String hostname) {}

  @Test
  @DisplayName("単純なホスト名は有効")
  void acceptsSimpleHostname() {
    assertThat(validator.validate(new Target("web-prod-01"))).isEmpty();
  }

  @Test
  @DisplayName("FQDN（ドメイン付きホスト名）は有効")
  void acceptsFqdn() {
    assertThat(validator.validate(new Target("web-prod-01.example.com"))).isEmpty();
  }

  @Test
  @DisplayName("使用できない文字を含むホスト名は無効")
  void rejectsInvalidCharacters() {
    assertThat(validator.validate(new Target("invalid_host!"))).hasSize(1);
  }

  @Test
  @DisplayName("null は有効（必須チェックは別の制約で行う）")
  void acceptsNull() {
    assertThat(validator.validate(new Target(null))).isEmpty();
  }
}
