package org.wangyao.testjenkins02.code.netty.service.impl;

/**
 *
 * @author WangYao
 * date: 2026/11/29/10:09
 * description:
 */

import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.mqtt.DeviceMessage1;
import org.wangyao.testjenkins02.code.netty.service.DeviceMessageService;

@Service
public class DeviceMessageServiceImpl
        implements DeviceMessageService {

    @Override
    public void handle(DeviceMessage1 message) {

        switch (message.getMessageType()) {
            case 1:
                // 处理遥测数据
                handleTelemetry(message);
                break;

            case 2:
                // 处理告警数据
                handleAlarm(message);
                break;

            default:
                throw new IllegalArgumentException(
                        "不支持的消息类型: "
                                + message.getMessageType()
                );
        }
    }

    private void handleTelemetry(DeviceMessage1 message) {
        // TODO 更新设备状态、保存遥测数据
        System.out.println("处理遥测消息");
    }

    private void handleAlarm(DeviceMessage1 message) {
        // TODO 保存告警、触发告警通知
        System.out.println("处理告警消息");
    }
}
