package org.wangyao.testjenkins02.code.netty;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

/**
 *
 * @author WangYao
 * date: 2026/12/02/22:47
 * description:缓冲区只负责保存最新数据，不负责写数据库。
 *
 * 可以每秒执行一次批量消费：
 */
@Component
@Slf4j
public class TelemetryFlushJob {

    @Resource
    private TelemetryBuffer telemetryBuffer;

//    @Resource
//    private TelemetryPersistenceService persistenceService;

    @Scheduled(fixedDelay = 1000)
    public void flush() {

        List<DeviceTelemetry> batch =
                telemetryBuffer.drain();

        if (batch.isEmpty()) {
            return;
        }

        try {
//            persistenceService.saveBatch(batch);
        } catch (Exception e) {
            // 写入失败，重新放回缓冲区
            for (DeviceTelemetry telemetry : batch) {
                telemetryBuffer.offer(telemetry);
            }

            log.error("遥测批量写入失败，数量={}", batch.size(), e);
        }
    }
}