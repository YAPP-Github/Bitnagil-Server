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
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.repository.configuration.EnableRedisRepositories;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Profile("prod")
@Configuration("infrastructureProdRedisConfig")
@EnableRedisRepositories(basePackages = "bitnagil.infrastructure.auth.jwt")
public class ProdRedisConfig {

    @Value("${spring.data.redis.ssl.enabled}")
    private boolean sslEnabled;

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
        RedisClusterConfiguration clusterConfig =
            new RedisClusterConfiguration(Arrays.asList(clusterNodes.split(",")));
        clusterConfig.setMaxRedirects(maxRedirects);

        LettuceClientConfiguration.LettuceClientConfigurationBuilder clientConfigBuilder =
            LettuceClientConfiguration.builder().commandTimeout(commandTimeout);
        if (sslEnabled) {
            clientConfigBuilder.useSsl();
        }
        if (!refreshPeriod.isZero()) {
            clientConfigBuilder.clientOptions(clusterClientOptions());
        }

        return new LettuceConnectionFactory(clusterConfig, clientConfigBuilder.build());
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
            .socketOptions(SocketOptions.builder()
                .connectTimeout(Duration.ofSeconds(2))
                .keepAlive(true)
                .build())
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
