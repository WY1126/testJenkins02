package org.wangyao.testjenkins02.code.iotgateway.protocol.encode;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.command.entity.DeviceCommand;

/**
 *
 * @author WangYao
 * date: 2026/12/13/18:31
 * description: 二进制命令编码器
 */
@Component
public class BinaryCommandEncoder {

    public byte[] encode(DeviceCommand command) {

        ByteBuf buffer = Unpooled.buffer();

        buffer.writeShort(0xAA55);
        buffer.writeByte(0x04);
        buffer.writeByte(10);

        // commandId：4字节
        buffer.writeInt(Integer.parseInt(command.getCommandId()));

        // shadowVersion：4字节
        buffer.writeInt(command.getShadowVersion().intValue());

        // maxAltitude：2字节
        Integer altitude = (Integer) command.getParams()
                .get("maxAltitude");

        buffer.writeShort(altitude);

        // CRC16
        byte[] data = new byte[buffer.readableBytes()];
        buffer.getBytes(0, data);

        int crc = crc16CcittFalse(data);

        buffer.writeShort(crc);

        byte[] result = new byte[buffer.readableBytes()];
        buffer.readBytes(result);

        buffer.release();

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
