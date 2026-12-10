package org.wangyao.testjenkins02.code.iotgateway.protocol;

import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 *
 * @author WangYao
 * date: 2026/12/10/09:36
 * description:
 */
@Component
public class UavBinaryProtocolParser implements ProtocolParser {

    private static final int FRAME_HEADER_LENGTH = 4;
    private static final int CRC_LENGTH = 2;

    private static final int MSG_TELEMETRY = 0x01;

    @Override
    public String getProtocolType() {
        return "UAV_BINARY_B";
    }

    @Override
    public DeviceTelemetry parse(byte[] data) {
        // 放入上一节的完整二进制解析逻辑
        return parseBinaryFrame(data);
    }

//    private DeviceTelemetry parseBinaryFrame(byte[] data) {
//        // 这里复用上一节的帧头、长度、CRC 和字段解析代码
//        // 不要重复编写另一套 CRC 算法
//        return null; // 替换为上一节的实际解析实现
//    }


    public DeviceTelemetry parseBinaryFrame(byte[] data) {

        // 1. 基本长度检查
        if (data == null || data.length < 15) {
            throw new IllegalArgumentException("数据帧长度不足");
        }

        // 2. 检查帧头
        if ((data[0] & 0xFF) != 0xAA
                || (data[1] & 0xFF) != 0x55) {
            throw new IllegalArgumentException("帧头错误");
        }

        // 3. 检查消息类型
        int messageType = data[2] & 0xFF;

        if (messageType != MSG_TELEMETRY) {
            throw new IllegalArgumentException("不支持的消息类型");
        }

        // 4. 检查长度
        int payloadLength = data[3] & 0xFF;

        int expectedLength =
                FRAME_HEADER_LENGTH + payloadLength + CRC_LENGTH;

        if (data.length != expectedLength || payloadLength != 9) {
            throw new IllegalArgumentException("数据帧长度字段错误");
        }

        // 5. 校验 CRC16
        int expectedCrc =
                ((data[data.length - 2] & 0xFF) << 8)
                        | (data[data.length - 1] & 0xFF);

        int actualCrc = crc16(data, 0, data.length - 2);

        if (expectedCrc != actualCrc) {
            throw new IllegalArgumentException("CRC16 校验失败");
        }

        // 6. 读取业务字段，大端序
        ByteBuffer buffer = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN);

        buffer.position(4);

        DeviceTelemetry telemetry = new DeviceTelemetry();

        // 电量：1 字节
        telemetry.setBattery(buffer.get() & 0xFF);

        // 高度：4 字节，单位厘米
        long altitudeCm = Integer.toUnsignedLong(buffer.getInt());

        telemetry.setAltitude(altitudeCm / 100.0);

        // 时间戳：4 字节，Unix 秒
        long reportTime = Integer.toUnsignedLong(buffer.getInt());

        telemetry.setReportTime(reportTime * 1000L);

        return telemetry;
    }

    /**
     * CRC-16/CCITT-FALSE
     * 初始值：0xFFFF
     * 多项式：0x1021
     */
    private int crc16(byte[] data, int offset, int length) {

        int crc = 0xFFFF;

        for (int i = offset; i < offset + length; i++) {

            crc ^= (data[i] & 0xFF) << 8;

            for (int j = 0; j < 8; j++) {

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