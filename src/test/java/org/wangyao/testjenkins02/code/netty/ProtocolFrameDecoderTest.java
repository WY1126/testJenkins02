package org.wangyao.testjenkins02.code.netty;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.codec.CorruptedFrameException;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProtocolFrameDecoderTest {

    private static final byte[] PAYLOAD =
            "{\"deviceId\":\"TCP-UAV-V1\"}".getBytes(StandardCharsets.UTF_8);

    private byte[] buildFrame(int messageType, byte[] payload) {
        ByteBuf buf = Unpooled.buffer();
        try {
            buf.writeShort(0x55AA);        // magic
            buf.writeShort(messageType);   // messageType
            buf.writeInt(payload.length);  // bodyLength
            buf.writeBytes(payload);       // payload
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return bytes;
        } finally {
            buf.release();
        }
    }

    @Test
    void decodeValidFrameToProtocolFrame() {
        EmbeddedChannel channel = new EmbeddedChannel(new ProtocolFrameDecoder());

        channel.writeInbound(Unpooled.wrappedBuffer(buildFrame(1, PAYLOAD)));

        ProtocolFrame frame = channel.readInbound();
        assertNotNull(frame);
        assertEquals(1, frame.getMessageType());
        assertArrayEquals(PAYLOAD, frame.getPayload());
        assertNull(channel.readInbound());
        assertFalse(channel.finish());
    }

    @Test
    void invalidMagicThrowsCorruptedFrameException() {
        EmbeddedChannel channel = new EmbeddedChannel(new ProtocolFrameDecoder());

        // 全 0，magic=0x0000 != 0x55AA
        ByteBuf bad = Unpooled.wrappedBuffer(new byte[8]);
        try {
            assertThrows(CorruptedFrameException.class,
                    () -> channel.writeInbound(bad));
        } finally {
            if (bad.refCnt() > 0) {
                bad.release();
            }
        }
    }

    @Test
    void lengthMismatchThrowsCorruptedFrameException() {
        EmbeddedChannel channel = new EmbeddedChannel(new ProtocolFrameDecoder());

        ByteBuf bad = Unpooled.buffer();
        bad.writeShort(0x55AA);
        bad.writeShort(1);
        bad.writeInt(PAYLOAD.length + 5); // 头部声明长度比实际多 5
        bad.writeBytes(PAYLOAD);

        try {
            assertThrows(CorruptedFrameException.class,
                    () -> channel.writeInbound(bad));
        } finally {
            if (bad.refCnt() > 0) {
                bad.release();
            }
        }
    }

    @Test
    void fullPipelineReassemblesFragmentedFrame() {
        EmbeddedChannel channel = new EmbeddedChannel(
                new LengthFieldBasedFrameDecoder(
                        1024 * 1024, 4, 4, 0, 0),
                new ProtocolFrameDecoder()
        );

        byte[] fullFrame = buildFrame(2, PAYLOAD);
        int split = fullFrame.length / 2;

        // 模拟半包：先只写前半部分
        channel.writeInbound(
                Unpooled.wrappedBuffer(fullFrame, 0, split));
        assertNull(channel.readInbound());

        // 再补后半部分
        channel.writeInbound(
                Unpooled.wrappedBuffer(
                        fullFrame, split, fullFrame.length - split));

        ProtocolFrame frame = channel.readInbound();
        assertNotNull(frame);
        assertEquals(2, frame.getMessageType());
        assertArrayEquals(PAYLOAD, frame.getPayload());
        assertNull(channel.readInbound());
        assertFalse(channel.finish());
    }
}