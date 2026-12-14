package org.wangyao.testjenkins02.code.iotgateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

/**
 *
 * @author WangYao
 * date: 2026/12/13/20:39
 * description:
 */
@Configuration
public class CommandSchedulerConfig {

    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService commandScheduler() {
        return Executors.newScheduledThreadPool(2);
    }
}
