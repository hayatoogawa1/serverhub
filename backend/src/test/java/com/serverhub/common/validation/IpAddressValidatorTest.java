package com.serverhub.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class IpAddressValidatorTest {

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  record Target(@IpAddress String ip) {}

  @Test
  @DisplayName("IPv4 形式は有効")
  void acceptsIpv4() {
    assertThat(validator.validate(new Target("192.168.0.1"))).isEmpty();
  }

  @Test
  @DisplayName("IPv6 形式は有効")
  void acceptsIpv6() {
    assertThat(validator.validate(new Target("::1"))).isEmpty();
  }

  @Test
  @DisplayName("null は有効（必須チェックは別の制約で行う）")
  void acceptsNull() {
    assertThat(validator.validate(new Target(null))).isEmpty();
  }

  @Test
  @DisplayName("IP アドレスとして不正な形式は無効")
  void rejectsInvalidFormat() {
    assertThat(validator.validate(new Target("not-an-ip"))).hasSize(1);
  }
}
