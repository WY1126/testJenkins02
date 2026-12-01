package org.wangyao.testjenkins02.code.mqtt.adapter;

import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.mqtt.DeviceMessage1;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapter;
import org.wangyao.testjenkins02.code.netty.ProtocolFrame;

import java.nio.charset.StandardCharsets;

/**
 *
 * @author WangYao
 * date: 2026/11/29/10:38
 * description:
 */

@Component
public class UavTcpProtocolAdapter implements ProtocolAdapter {

    @Override
    public String getProtocol() {
        return "TCP-UAV-V1";
    }

    @Override
    public DeviceMessage1 decode(ProtocolFrame frame) {

        String json = new String(
                frame.getPayload(),
                StandardCharsets.UTF_8
        );

        // 实际项目使用 Jackson / Fastjson2 解析 JSON
        DeviceMessage1 message = new DeviceMessage1();

        message.setMessageType(frame.getMessageType());
        message.setPayload(frame.getPayload());

        // TODO 解析 JSON，填充 deviceId、遥测数据等
        return message;
    }
}
