package org.wangyao.testjenkins02.code.iotgateway.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;
import org.wangyao.testjenkins02.code.iotgateway.service.impl.DeviceTelemetryOrderService;

import javax.annotation.Resource;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:46
 * description:
 */
@Service
@RequiredArgsConstructor
public class DeviceMessageService {

    @Resource
    private DeviceChannelManager deviceChannelManager;

    @Resource
    private DeviceStatusService deviceStatusService;

    @Resource
    private DeviceTelemetryOrderService orderService;

    public void process(
            DeviceSession session,
            DeviceTelemetry telemetry) {

        // 1. 检查连接是否仍然有效
        if (!deviceChannelManager.isCurrentSession(session)) {
            return;
        }

        // 2. 设置设备信息
        telemetry.setDeviceId(session.getDeviceId());
        telemetry.setProtocolType(session.getProtocolType());
        telemetry.setReceiveTime(System.currentTimeMillis());

        // 3. 判断遥测是否过期
        if (!orderService.isLatest(telemetry)) {

            System.out.println(
                    "拒绝过期遥测：deviceId="
                            + telemetry.getDeviceId()
                            + ", reportTime="
                            + telemetry.getReportTime()
            );

            return;
        }

        // 4. 更新 Redis 最新状态
        deviceStatusService.updateStatus(session, telemetry);

        // 5. 后续业务处理
    }
}