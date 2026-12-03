package org.wangyao.testjenkins02.code.config;


import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;


/**
 *
 * @author WangYao
 * date: 2026/12/02/21:29
 * description: 每个设备 分配一个固定的单线程的线程池
 */

@Component
public class DeviceSerialExecutor {

    /**
     * 固定分片数量
     */
    private static final int STRIPE_COUNT = 8;

    /**
     * 每个分片最多排队 1000 个任务
     */
    private static final int QUEUE_CAPACITY = 1000;

    private final ThreadPoolExecutor[] executors = new ThreadPoolExecutor[STRIPE_COUNT];

    public DeviceSerialExecutor() {
        for (int i = 0; i < STRIPE_COUNT; i++) {
            int finalI = i;
            executors[i] = new ThreadPoolExecutor(
                    1,
                    1,
                    0L,
                    TimeUnit.MILLISECONDS,
                    new ArrayBlockingQueue<>(QUEUE_CAPACITY),
                    runnable -> {
                        Thread thread = new Thread(
                                runnable,
                                "device-serial-" + finalI
                        );
                        thread.setDaemon(false);
                        return thread;
                    },
                    new ThreadPoolExecutor.AbortPolicy()
            );
        }
    }

    /**
     * 同一 deviceId 的任务进入同一个单线程执行器
     */
    public void execute(String deviceId, Runnable task) {
        if (deviceId == null || deviceId.trim().isEmpty()) {
            throw new IllegalArgumentException("deviceId不能为空");
        }

        int index = Math.floorMod(
                deviceId.hashCode(),
                STRIPE_COUNT
        );

        executors[index].execute(task);
    }

    @PreDestroy
    public void shutdown() {
        for (ThreadPoolExecutor executor : executors) {
            executor.shutdown();
        }
    }
}
