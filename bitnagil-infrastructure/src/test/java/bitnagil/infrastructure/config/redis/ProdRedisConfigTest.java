package bitnagil.infrastructure.config.redis;

import static org.assertj.core.api.Assertions.assertThat;

import io.lettuce.core.cluster.ClusterClientOptions;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

class ProdRedisConfigTest {

    private static final Map<String, Object> AWS = Map.of(
        "spring.data.redis.ssl.enabled", "true",
        "spring.data.redis.cluster.nodes", "localhost:1",
        "spring.data.redis.cluster.max-redirects", "3");

    private static final Map<String, Object> NCP = Map.of(
        "spring.data.redis.ssl.enabled", "false",
        "spring.data.redis.cluster.nodes", "localhost:1,localhost:2,localhost:3",
        "spring.data.redis.cluster.max-redirects", "3",
        "spring.data.redis.cluster.refresh-period", "30s",
        "spring.data.redis.command-timeout", "3s");

    @Test
    @DisplayName("새 설정이 없으면 AWS에서 쓰던 접속 방식이 그대로 유지된다")
    void keepsExistingBehaviorByDefault() {
        LettuceClientConfiguration client = clientConfiguration(AWS);

        assertThat(client.isUseSsl()).isTrue();
        assertThat(client.getCommandTimeout()).isEqualTo(Duration.ofSeconds(60));
        assertThat(client.getClientOptions().orElseThrow()).isNotInstanceOf(ClusterClientOptions.class);
    }

    @Test
    @DisplayName("NCP 설정이면 노드 구성을 주기적으로 갱신하고 명령을 3초까지만 기다린다")
    void refreshesTopologyWhenConfigured() {
        LettuceClientConfiguration client = clientConfiguration(NCP);

        assertThat(client.isUseSsl()).isFalse();
        assertThat(client.getCommandTimeout()).isEqualTo(Duration.ofSeconds(3));
        ClusterClientOptions options = (ClusterClientOptions) client.getClientOptions().orElseThrow();
        assertThat(options.getTopologyRefreshOptions().isPeriodicRefreshEnabled()).isTrue();
        assertThat(options.getTopologyRefreshOptions().getRefreshPeriod()).isEqualTo(Duration.ofSeconds(30));
        assertThat(options.getTopologyRefreshOptions().getAdaptiveRefreshTriggers()).isNotEmpty();
    }

    private LettuceClientConfiguration clientConfiguration(Map<String, Object> properties) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("prod");
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", properties));
            context.getBeanFactory().setConversionService(ApplicationConversionService.getSharedInstance());
            context.register(ProdRedisConfig.class);
            context.getDefaultListableBeanFactory().setAllowBeanDefinitionOverriding(true);
            context.refresh();
            return context.getBean(LettuceConnectionFactory.class).getClientConfiguration();
        }
    }
}
