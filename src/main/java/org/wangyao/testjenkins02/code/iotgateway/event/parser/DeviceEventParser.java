package org.wangyao.testjenkins02.code.iotgateway.event.parser;

import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.event.entity.DeviceEventMessage;

import java.util.HashMap;
import java.util.Map;

@Component
public class DeviceEventParser {

    /**
     * 解析事件 Payload
     *
     * 注意：传入的是 Payload，不包含 AA55、消息类型、长度和 CRC。
     */
    public DeviceEventMessage parse(String deviceId, byte[] payload) {

        if (payload == null || payload.length < 11) {
            throw new IllegalArgumentException("事件 Payload 长度不足");
        }

        int offset = 0;

        // 1. eventId：uint32
        long eventId = readUnsignedInt(payload, offset);
        offset += 4;

        // 2. eventCode：uint8
        int eventCode = payload[offset++] & 0xFF;

        // 3. level：uint8
        int level = payload[offset++] & 0xFF;

        // 4. eventTime：uint32，Unix 秒
        long eventTime = readUnsignedInt(payload, offset);
        offset += 4;

        // 5. dataLength：uint8
        int dataLength = payload[offset++] & 0xFF;

        // 6. 校验数据长度
        if (payload.length - offset != dataLength) {
            throw new IllegalArgumentException(
                    "事件数据长度不匹配，声明长度=" + dataLength
                            + "，实际长度=" + (payload.length - offset));
        }

        // 7. 解析事件参数
        Map<String, Object> eventData = parseEventData(eventCode, payload, offset, dataLength);

        DeviceEventMessage message = new DeviceEventMessage();
        message.setDeviceId(deviceId);
        message.setEventId(eventId);
        message.setEventCode(eventCode);
        message.setEventIdentifier(getEventIdentifier(eventCode));
        message.setLevel(level);
        message.setEventTime(eventTime);
        message.setEventData(eventData);

        return message;
    }

    /**
     * 根据事件编码解析参数
     */
    private Map<String, Object> parseEventData(
            int eventCode, byte[] payload, int offset, int dataLength) {

        Map<String, Object> data = new HashMap<>();

        switch (eventCode) {

            // 低电量事件
            case 0x01:
                if (dataLength != 1) {
                    throw new IllegalArgumentException(
                            "低电量事件参数长度必须为1");
                }

                int battery = payload[offset] & 0xFF;

                if (battery > 100) {
                    throw new IllegalArgumentException(
                            "电量数值不合法：" + battery);
                }

                data.put("battery", battery);
                break;

            // 设备故障事件
            case 0x02:
                if (dataLength != 2) {
                    throw new IllegalArgumentException(
                            "设备故障事件参数长度必须为2");
                }

                int faultCode =
                        ((payload[offset] & 0xFF) << 8)
                                | (payload[offset + 1] & 0xFF);

                data.put("faultCode", faultCode);
                break;

            default:
                throw new IllegalArgumentException(
                        "不支持的事件编码：" + eventCode);
        }

        return data;
    }

    /**
     * 获取物模型事件标识
     */
    private String getEventIdentifier(int eventCode) {

        switch (eventCode) {
            case 0x01:
                return "lowBattery";
            case 0x02:
                return "deviceFault";
            default:
                throw new IllegalArgumentException(
                        "未知事件编码：" + eventCode);
        }
    }

    /**
     * 大端序读取 uint32
     */
    private long readUnsignedInt(byte[] data, int offset) {

        return ((long) (data[offset] & 0xFF) << 24)
                | ((long) (data[offset + 1] & 0xFF) << 16)
                | ((long) (data[offset + 2] & 0xFF) << 8)
                | ((long) (data[offset + 3] & 0xFF));
    }
}