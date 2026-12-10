package org.wangyao.testjenkins02.code.iotgateway.handler;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;
import org.wangyao.testjenkins02.code.iotgateway.processor.DeviceTelemetryProcessor;
import org.wangyao.testjenkins02.code.iotgateway.protocol.UavBinaryProtocolParser;

/**
 *
 * @author WangYao
 * date: 2026/12/10/09:38
 * description:
 */
@Component
@ChannelHandler.Sharable
public class BinaryDeviceMessageHandler
        extends SimpleChannelInboundHandler<ByteBuf> {

    private final DeviceTelemetryProcessor processor;

    public BinaryDeviceMessageHandler(DeviceTelemetryProcessor processor) {
        this.processor = processor;
    }

    @Override
    protected void channelRead0(
            ChannelHandlerContext ctx,
            ByteBuf frame) {

        byte[] data = new byte[frame.readableBytes()];

        frame.getBytes(frame.readerIndex(), data);

        processor.process(ctx, data);
    }
}