package org.wangyao.testjenkins02.code.iotgateway.protocol.decode;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 *
 * @author WangYao
 * date: 2026/12/10/09:35
 * description:二进制解码器
 */
@Slf4j
public class UavBinaryFrameDecoder extends ByteToMessageDecoder {

    private static final Map<Integer, Integer> EXPECTED_LEN = Collections.singletonMap(0x01, 9);

    private static final int MAGIC_1 = 0xAA;
    private static final int MAGIC_2 = 0x55;

    private static final int HEADER_LENGTH = 4;
    private static final int CRC_LENGTH = 2;

    private static final int MAX_PAYLOAD_LENGTH = 64;

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        while (true) {
            if (in.readableBytes() < HEADER_LENGTH) {
                return;                        // 连头都不全，等下一批
            }

            int start = in.readerIndex();
//            log.info("检查帧头: readerIndex={}, readableBytes={}, first={}, second={}, hex={}",
//                    start,
//                    in.readableBytes(),
//                    in.getUnsignedByte(start),
//                    in.getUnsignedByte(start + 1),
//                    ByteBufUtil.hexDump(in));

            // 帧头不对：丢 1 字节重新同步，不报错
            if (in.getUnsignedByte(start) != MAGIC_1
                    || in.getUnsignedByte(start + 1) != MAGIC_2) {
                in.skipBytes(1);
//                System.out.println("111");
                continue;
            }

            int msgType = in.getUnsignedByte(start + 2);
            int payloadLength = in.getUnsignedByte(start + 3);

            // 只允许认证帧和遥测帧 心跳帧 命令帧
            if (msgType != 0x00 && msgType != 0x01 && msgType != 0x03 && msgType != 0x04 && msgType != 0x05 && msgType != 0x06 ) {
                log.warn("未知消息类型: {}", msgType);
                in.skipBytes(1);
                continue;
            }

            // 遥测帧固定 9 字节
            if (msgType == 0x01 && payloadLength != 9) {
                log.warn("遥测帧长度错误: {}", payloadLength);
                in.skipBytes(1);
                continue;
            }

            // 认证帧长度可变，但不能超过最大限制
            if (payloadLength > MAX_PAYLOAD_LENGTH) {
                log.warn("Payload 超长: {}", payloadLength);
                in.skipBytes(1);
                continue;
            }

            int frameLength = HEADER_LENGTH + payloadLength + CRC_LENGTH;

//            log.info("收到二进制数据: readableBytes={}, msgType={}, payloadLength={}, frameLength={}, hex={}",
//                    in.readableBytes(),
//                    msgType,
//                    payloadLength,
//                    frameLength,
//                    io.netty.buffer.ByteBufUtil.hexDump(in, start, in.readableBytes()));

            if (in.readableBytes() < frameLength) {
                log.warn("数据不完整，等待下一批: 当前={}，需要={}",
                        in.readableBytes(), frameLength);
                return;
            }

//            out.add(in.readRetainedSlice(frameLength));

            ByteBuf frame = in.readRetainedSlice(frameLength);
            log.info("完整二进制帧解码成功: {}", ByteBufUtil.hexDump(frame));
            out.add(frame);
        }
    }

}