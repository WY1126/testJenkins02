package org.wangyao.testjenkins02.code.mqtt.adapter;

import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.mqtt.DeviceMessage1;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapter;
import org.wangyao.testjenkins02.code.netty.ProtocolFrame;

/**
 *
 * @author WangYao
 * date: 2026/11/26/22:27
 * description:
 */
@Component
public class MqttProtocolAdapter implements ProtocolAdapter {
    @Override
    public String getProtocol() {
        return "MQTT";
    }

    @Override
    public DeviceMessage1 decode(ProtocolFrame payload) {
        return new DeviceMessage1();
    }
}
