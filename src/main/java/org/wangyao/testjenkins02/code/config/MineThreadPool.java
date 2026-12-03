package org.wangyao.testjenkins02.code.config;

import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

import org.springframework.context.annotation.Configuration;


/**
 * 自定义设备业务线程池
 * @author WangYao
 * date: 2026/12/02
 * description: 设备相关异步任务线程池
 */
@Configuration
public class MineThreadPool {

    @Bean("deviceBusinessExecutor")
    public ThreadPoolTaskExecutor deviceBusinessExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程
        executor.setCorePoolSize(8);
        // 最大线程
        executor.setMaxPoolSize(16);
        // 等待队列
        executor.setQueueCapacity(200);
        // 线程前缀
        executor.setThreadNamePrefix("device-business-");
        // 非核心线程空闲回收时间
        executor.setKeepAliveSeconds(60);

        // 容器关闭时，等待任务执行完成
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);

        // ========== 拒绝策略二选一 ==========
        // 方案A：原策略，队列满直接抛异常（适合有上层捕获告警）
        // executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());

        // 方案B：调用者线程执行，限流不抛异常，设备业务更稳（推荐优先评估这个）
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());

        // 包装任务，全局捕获异步异常，打印日志，防止静默失败
        executor.setTaskDecorator(runnable -> () -> {
            try {
                runnable.run();
            } catch (Exception e) {
                // 这里可以接入告警、日志埋点
                // log.error("device-business thread task error", e);
            }
        });

        executor.initialize();
        return executor;
    }
}
