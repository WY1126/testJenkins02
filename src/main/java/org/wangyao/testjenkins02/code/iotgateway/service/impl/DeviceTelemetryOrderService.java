package org.wangyao.testjenkins02.code.iotgateway.service.impl;

import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 *
 * @author WangYao
 * date: 2026/12/13/17:14
 * description:
 */
@Service
public class DeviceTelemetryOrderService {

    /**
     * 每个设备最后一次成功处理的遥测时间
     */
    private final ConcurrentHashMap<String, Long> latestReportTimeMap =
            new ConcurrentHashMap<>();

    /**
     * 判断遥测数据是否为最新数据
     */
    public boolean isLatest(DeviceTelemetry telemetry) {

        String deviceId = telemetry.getDeviceId();

        Long reportTime = telemetry.getReportTime();

        if (reportTime == null || reportTime <= 0) {
            return false;
        }

        AtomicBoolean accepted = new AtomicBoolean(false);

        latestReportTimeMap.compute(deviceId, (key, oldTime) -> {

            if (oldTime == null || reportTime > oldTime) {

                accepted.set(true);

                return reportTime;
            }

            return oldTime;
        });

        return accepted.get();
    }
}