package org.wangyao.testjenkins02.code.iotgateway.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:46
 * description:
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceMessageService {

    private final DeviceStatusService deviceStatusService;
    private final DeviceChannelManager deviceChannelManager;

    public void process(DeviceSession session,
                        DeviceTelemetry telemetry) {


        if (!deviceChannelManager.isCurrentSession(session)) {
            return;
        }

        telemetry.setDeviceId(session.getDeviceId());
        telemetry.setProtocolType(session.getProtocolType());
        telemetry.setReceiveTime(System.currentTimeMillis());

        // 1. 更新 Redis 最新状态
        deviceStatusService.updateStatus(session, telemetry);

        // 2. 保存历史遥测（下一步接数据库）
        log.info("保存历史遥测: deviceId={}, battery={}, altitude={}",
                telemetry.getDeviceId(),
                telemetry.getBattery(),
                telemetry.getAltitude());

        // 3. 检查低电量告警
        if (telemetry.getBattery() != null
                && telemetry.getBattery() < 20) {
            log.warn("设备低电量告警: deviceId={}, battery={}",
                    session.getDeviceId(),
                    telemetry.getBattery());
        }
    }
}