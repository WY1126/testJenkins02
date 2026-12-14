package org.wangyao.testjenkins02.code.iotgateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

@Configuration
public class IotExecutorConfig {

    /**
     * 设备影子同步线程池
     */
    @Bean(name = "shadowSyncExecutor", destroyMethod = "shutdown")
    public ScheduledExecutorService shadowSyncExecutor() {

        AtomicInteger threadNumber = new AtomicInteger(1);

        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(runnable, "shadow-sync-" + threadNumber.getAndIncrement());

            // 非守护线程，交由 Spring 生命周期关闭
            thread.setDaemon(false);

            return thread;
        };

        ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(2, threadFactory);

        // 取消任务后及时清理队列
        executor.setRemoveOnCancelPolicy(true);

        return executor;
    }
}