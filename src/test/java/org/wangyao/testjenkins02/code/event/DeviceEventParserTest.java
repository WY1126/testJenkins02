package org.wangyao.testjenkins02.code.event;

import org.junit.jupiter.api.Test;
import org.wangyao.testjenkins02.code.iotgateway.event.entity.DeviceEventMessage;
import org.wangyao.testjenkins02.code.iotgateway.event.parser.DeviceEventParser;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 *
 * @author WangYao
 * date: 2026/12/16/16:12
 * description:
 */
public class DeviceEventParserTest {

    @Test
    public void testLowBatteryEvent() {

        ByteBuffer buffer = ByteBuffer.allocate(12);
        buffer.order(ByteOrder.BIG_ENDIAN);

        buffer.putInt(1001);          // eventId
        buffer.put((byte) 0x01);      // eventCode
        buffer.put((byte) 0x02);      // level
        buffer.putInt(1733952000);    // eventTime
        buffer.put((byte) 1);         // dataLength
        buffer.put((byte) 15);        // battery

        DeviceEventParser parser = new DeviceEventParser();

        DeviceEventMessage message = parser.parse("UAV002", buffer.array());

        System.out.println("设备：" + message.getDeviceId());
        System.out.println("事件编号：" + message.getEventId());
        System.out.println("事件标识：" + message.getEventIdentifier());
        System.out.println("事件级别：" + message.getLevel());
        System.out.println("事件时间：" + message.getEventTime());
        System.out.println("事件参数：" + message.getEventData());
    }
}