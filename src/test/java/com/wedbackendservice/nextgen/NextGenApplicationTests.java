package com.wedbackendservice.nextgen;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:nextgen_app_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
      "minio.access-key=test-access",
      "minio.secret-key=test-secret",
      "jwt.signed-key=test-only-hs512-signing-key-not-used-in-production-0123456789abcdef0123456789abcdef",
      "spring.kafka.listener.auto-startup=false"
    })
class NextGenApplicationTests {

  @Test
  void contextLoads() {}
}
