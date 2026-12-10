package org.wangyao.testjenkins02.code.iotgateway.service;

import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:46
 * description:
 */
@Service
public class DeviceMessageService {

    public void process(DeviceSession session, DeviceTelemetry telemetry) {

        // 1. 补充服务端可信设备信息
        telemetry.setDeviceId(session.getDeviceId());

        telemetry.setProtocolType(session.getProtocolType());

        telemetry.setReceiveTime(System.currentTimeMillis());

        // 2. 更新设备最新状态
        updateDeviceLatestState(telemetry);

        // 3. 保存历史遥测数据
        saveTelemetryHistory(telemetry);

        // 4. 判断告警
        checkAlarm(telemetry);
    }

    private void updateDeviceLatestState(DeviceTelemetry telemetry) {

        System.out.println("更新设备最新状态：" + telemetry.toString());
    }

    private void saveTelemetryHistory(DeviceTelemetry telemetry) {
        System.out.println("保存历史遥测：" + telemetry.toString());
    }

    private void checkAlarm(DeviceTelemetry telemetry) {

        if (telemetry.getBattery() != null && telemetry.getBattery() < 20) {
            System.out.println("低电量告警：" + telemetry.getDeviceId());
        }
    }
}