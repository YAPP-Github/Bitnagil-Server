package bitnagil.auth.security;

import static org.assertj.core.api.Assertions.assertThat;

import bitnagil.auth.security.oauth2.CustomOAuth2UserService;
import bitnagil.infrastructure.auth.jwt.JwtTokenService;
import bitnagil.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** 관리 포트 분리 여부에 따라 actuator가 어디에서 열리는지 실제 포트로 확인합니다. */
class ActuatorAccessTest {

    private static final String KAKAO = "spring.security.oauth2.client.registration.kakao.";
    private static final String PROVIDER = "spring.security.oauth2.client.provider.kakao.";

    @Configuration
    @EnableAutoConfiguration(exclude = {
        DataSourceAutoConfiguration.class, HibernateJpaAutoConfiguration.class, FlywayAutoConfiguration.class,
        RedisAutoConfiguration.class, RedisRepositoriesAutoConfiguration.class})
    @Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class,
        JwtAccessDeniedHandler.class})
    static class TestApp {
    }

    abstract static class Base {
        @LocalServerPort int serverPort;
        @LocalManagementPort int managementPort;
        @Autowired TestRestTemplate rest;
        @MockitoBean JwtTokenService jwtTokenService;
        @MockitoBean UserRepository userRepository;
        @MockitoBean CustomOAuth2UserService customOAuth2UserService;

        int status(int port, String path) {
            return rest.getForEntity("http://localhost:" + port + path, String.class).getStatusCode().value();
        }
    }

    @Nested
    @DisplayName("관리 포트를 분리하면(NCP)")
    @SpringBootTest(classes = TestApp.class, webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "server-url=https://dev.bitnagil.com", "management.server.port=0",
        "management.endpoints.web.exposure.include=prometheus,health",
        "management.prometheus.metrics.export.enabled=true",
        KAKAO + "client-id=test", KAKAO + "client-secret=test", KAKAO + "redirect-uri=http://localhost/cb",
        KAKAO + "authorization-grant-type=authorization_code", PROVIDER + "authorization-uri=http://localhost/a",
        PROVIDER + "token-uri=http://localhost/t", PROVIDER + "user-info-uri=http://localhost/u",
        PROVIDER + "user-name-attribute=id"})
    class SeparatePort extends Base {
        @Test
        void actuatorOnlyOnManagementPort() {
            assertThat(managementPort).isNotEqualTo(serverPort);
            assertThat(status(managementPort, "/actuator/health")).isEqualTo(200);
            assertThat(status(managementPort, "/actuator/prometheus")).isEqualTo(200);
            assertThat(status(serverPort, "/actuator")).isEqualTo(401);
            assertThat(status(serverPort, "/actuator/health")).isEqualTo(401);
            assertThat(status(serverPort, "/actuator/prometheus")).isEqualTo(401);
        }

        @Test
        void kpiRequiresLogin() {
            assertThat(rest.postForEntity("http://localhost:" + serverPort + "/api/v1/kpi/calculate?year=2026&month=12",
                null, String.class).getStatusCode().value()).isEqualTo(401);
        }
    }

    @Nested
    @DisplayName("관리 포트를 분리하지 않으면(현재 AWS)")
    @SpringBootTest(classes = TestApp.class, webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "server-url=https://www.bitnagil.com",
        "management.endpoints.web.exposure.include=prometheus,health",
        "management.prometheus.metrics.export.enabled=true",
        KAKAO + "client-id=test", KAKAO + "client-secret=test", KAKAO + "redirect-uri=http://localhost/cb",
        KAKAO + "authorization-grant-type=authorization_code", PROVIDER + "authorization-uri=http://localhost/a",
        PROVIDER + "token-uri=http://localhost/t", PROVIDER + "user-info-uri=http://localhost/u",
        PROVIDER + "user-name-attribute=id"})
    class SamePort extends Base {
        @Test
        void actuatorStaysOpenForPrometheus() {
            assertThat(status(serverPort, "/actuator/health")).isEqualTo(200);
            assertThat(status(serverPort, "/actuator/prometheus")).isEqualTo(200);
        }
    }
}
