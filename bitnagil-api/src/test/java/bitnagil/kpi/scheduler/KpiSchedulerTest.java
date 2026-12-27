package bitnagil.kpi.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import bitnagil.kpi.service.KpiService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.MapPropertySource;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.scheduling.config.CronTask;

class KpiSchedulerTest {

    @Test
    @DisplayName("설정이 없으면 지금처럼 매월 1일 00:10에 실행된다")
    void runsMonthlyByDefault() {
        assertThat(registeredCrons(Map.of())).containsExactly("0 10 0 1 * ?");
    }

    @Test
    @DisplayName("schedule.kpi-cron이 -이면 예약되지 않는다")
    void canBeDisabled() {
        assertThat(registeredCrons(Map.of("schedule.kpi-cron", "-"))).isEmpty();
    }

    private List<String> registeredCrons(Map<String, Object> properties) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", properties));
            context.register(TestConfig.class);
            context.refresh();
            return context.getBean(ScheduledAnnotationBeanPostProcessor.class).getScheduledTasks().stream()
                .map(task -> ((CronTask) task.getTask()).getExpression())
                .toList();
        }
    }

    @Configuration
    @EnableScheduling
    @Import(KpiScheduler.class)
    static class TestConfig {
        @Bean
        KpiService kpiService() {
            return mock(KpiService.class);
        }
    }
}
