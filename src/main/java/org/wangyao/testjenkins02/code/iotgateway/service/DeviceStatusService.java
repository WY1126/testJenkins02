package org.wangyao.testjenkins02.code.iotgateway.service;

import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceStatus;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;

import java.util.Map;

/**
 *
 * @author WangYao
 * date: 2026/12/11/21:19
 * description:
 */
public interface DeviceStatusService {

    /**
     * 更新设备最新状态
     */
    void updateStatus(DeviceSession session, DeviceTelemetry telemetry);

    /**
     * 设备离线
     */
    void markOffline(String deviceId);

    /**
     * 查询设备最新状态
     */
    DeviceStatus getStatus(String deviceId);

    void updateTelemetry(String deviceId, Map<String, Object> properties, long reportTime);
}