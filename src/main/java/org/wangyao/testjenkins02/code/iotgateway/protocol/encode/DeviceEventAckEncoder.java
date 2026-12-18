package org.wangyao.testjenkins02.code.iotgateway.protocol.encode;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.springframework.stereotype.Component;

/**
 *
 * @author WangYao
 * date: 2026/12/17/10:16
 * description: 事件ACK编码器
 */
@Component
public class DeviceEventAckEncoder {

    /**
     * 构造事件 ACK 完整帧
     */
    public byte[] encode(long eventId, boolean success) {

        ByteBuf payload = Unpooled.buffer(5);

        payload.writeInt((int) eventId);
        payload.writeByte(success ? 0x01 : 0x00);

        byte[] payloadBytes = new byte[payload.readableBytes()];
        payload.readBytes(payloadBytes);
        payload.release();


        // CRC16
        byte[] data = new byte[payload.readableBytes()];
        payload.getBytes(0, data);

        int crc = crc16CcittFalse(data);

        // 使用你现有的 CRC16 工具类
//        int crc = Crc16Util.calculate(payloadBytes);

        ByteBuf frame = Unpooled.buffer(10);

        frame.writeByte(0xAA);
        frame.writeByte(0x55);
        frame.writeByte(0x07);
        frame.writeByte(0x05);
        frame.writeBytes(payloadBytes);
        frame.writeShort(crc);

        byte[] result = new byte[frame.readableBytes()];
        frame.readBytes(result);
        frame.release();

        return result;
    }

    private int crc16CcittFalse(byte[] data) {
        int crc = 0xFFFF;

        for (byte b : data) {
            crc ^= (b & 0xFF) << 8;

            for (int i = 0; i < 8; i++) {
                if ((crc & 0x8000) != 0) {
                    crc = ((crc << 1) ^ 0x1021) & 0xFFFF;
                } else {
                    crc = (crc << 1) & 0xFFFF;
                }
            }
        }

        return crc;
    }
}