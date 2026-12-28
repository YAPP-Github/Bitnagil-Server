package bitnagil.infrastructure.config.redis;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.TimeoutOptions;
import io.lettuce.core.cluster.ClusterClientOptions;
import io.lettuce.core.cluster.ClusterTopologyRefreshOptions;
import java.time.Duration;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.connection.RedisClusterConfiguration;
import org.springframework.data.redis.connection.RedisNode;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.repository.configuration.EnableRedisRepositories;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.util.StringUtils;

@Profile("prod")
@Configuration("infrastructureProdRedisConfig")
@EnableRedisRepositories(basePackages = "bitnagil.infrastructure.auth.jwt")
public class ProdRedisConfig {

    @Value("${spring.data.redis.ssl.enabled}")
    private boolean sslEnabled;

    // host:port. 값이 있으면 클러스터가 아닌 Redis 한 곳에 접속하고, 비어 있으면 cluster 설정을 쓴다(기존 동작).
    @Value("${spring.data.redis.standalone.node:}")
    private String standaloneNode;

    @Value("${spring.data.redis.cluster.nodes}")
    private String clusterNodes;

    @Value("${spring.data.redis.cluster.max-redirects}")
    private int maxRedirects;

    // 0이면 노드 구성을 다시 확인하지 않는다(기존 동작). 노드가 직접 노출되는 클러스터에서는 30s 정도로 설정한다.
    @Value("${spring.data.redis.cluster.refresh-period:0s}")
    private Duration refreshPeriod;

    // 기본값은 Lettuce 기본값과 같은 60초다.
    @Value("${spring.data.redis.command-timeout:60s}")
    private Duration commandTimeout;

    @Bean
    public LettuceConnectionFactory redisConnectionFactory() {
        LettuceClientConfiguration.LettuceClientConfigurationBuilder clientConfigBuilder =
            LettuceClientConfiguration.builder().commandTimeout(commandTimeout);
        if (sslEnabled) {
            clientConfigBuilder.useSsl();
        }
        if (StringUtils.hasText(standaloneNode)) {
            return standaloneConnectionFactory(clientConfigBuilder);
        }

        RedisClusterConfiguration clusterConfig =
            new RedisClusterConfiguration(Arrays.asList(clusterNodes.split(",")));
        clusterConfig.setMaxRedirects(maxRedirects);
        if (!refreshPeriod.isZero()) {
            clientConfigBuilder.clientOptions(clusterClientOptions());
        }

        return new LettuceConnectionFactory(clusterConfig, clientConfigBuilder.build());
    }

    /**
     * 예비 서버로 넘어가면 같은 주소가 다른 서버를 가리킵니다. 응답 없는 이전 연결을 계속 쓰지 않도록
     * 사용하기 전에 연결을 확인하고, 응답이 없으면 새로 연결합니다.
     */
    private LettuceConnectionFactory standaloneConnectionFactory(
        LettuceClientConfiguration.LettuceClientConfigurationBuilder clientConfigBuilder
    ) {
        clientConfigBuilder.clientOptions(ClientOptions.builder()
            .socketOptions(socketOptions())
            .timeoutOptions(TimeoutOptions.enabled())
            .build());

        RedisNode node = RedisNode.fromString(standaloneNode.trim());
        LettuceConnectionFactory factory = new LettuceConnectionFactory(
            new RedisStandaloneConfiguration(node.getHost(), node.getPort()), clientConfigBuilder.build());
        factory.setValidateConnection(true);
        return factory;
    }

    private SocketOptions socketOptions() {
        return SocketOptions.builder()
            .connectTimeout(Duration.ofSeconds(2))
            .keepAlive(true)
            .build();
    }

    /**
     * 마스터가 바뀌면 새 구성을 찾아 다시 연결하고, 응답 없는 노드를 오래 기다리지 않도록 합니다.
     */
    private ClientOptions clusterClientOptions() {
        return ClusterClientOptions.builder()
            .topologyRefreshOptions(ClusterTopologyRefreshOptions.builder()
                .enablePeriodicRefresh(refreshPeriod)
                .enableAllAdaptiveRefreshTriggers()
                .build())
            .socketOptions(socketOptions())
            .timeoutOptions(TimeoutOptions.enabled())
            .build();
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(LettuceConnectionFactory redisConnectionFactory) {
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
        redisTemplate.setConnectionFactory(redisConnectionFactory);
        redisTemplate.setKeySerializer(new StringRedisSerializer());
        redisTemplate.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        return redisTemplate;
    }
}
