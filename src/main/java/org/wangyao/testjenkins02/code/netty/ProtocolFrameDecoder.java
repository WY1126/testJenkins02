package org.wangyao.testjenkins02.code.netty;

/**
 *
 * @author WangYao
 * date: 2026/11/29/10:01
 * description: 解析完整协议帧
 */

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.CorruptedFrameException;
import io.netty.handler.codec.MessageToMessageDecoder;

import java.util.List;

public class ProtocolFrameDecoder extends MessageToMessageDecoder<ByteBuf> {

    private static final int MAGIC = 0x55AA;
    private static final int HEADER_LENGTH = 8;

    @Override
    protected void decode(
            ChannelHandlerContext ctx,
            ByteBuf frame,
            List<Object> out) {

        // 完整帧至少需要8字节协议头
        if (frame.readableBytes() < HEADER_LENGTH) {
            throw new CorruptedFrameException(
                    "协议帧长度不足"
            );
        }

        // 大端序读取协议头
        int magic = frame.readUnsignedShort();

        if (magic != MAGIC) {
            throw new CorruptedFrameException(
                    "非法魔数: " + Integer.toHexString(magic)
            );
        }

        int messageType = frame.readUnsignedShort();

        // unsigned int，使用long接收
        long bodyLength = frame.readUnsignedInt();

        // 校验数据体长度
        if (bodyLength != frame.readableBytes()) {
            throw new CorruptedFrameException(
                    "数据长度不匹配，headerLength="
                            + bodyLength
                            + ", actualLength="
                            + frame.readableBytes()
            );
        }

        // 读取数据体
        byte[] payload = new byte[(int) bodyLength];
        frame.readBytes(payload);

        // 输出完整协议帧，供 DeviceMessageHandler 消费
        out.add(new ProtocolFrame(messageType, payload));
    }
}