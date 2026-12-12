package org.wangyao.testjenkins02.code.iotgateway.handler;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.config.DeviceChannelAttr;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.processor.DeviceTelemetryProcessor;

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
    protected void channelRead0(ChannelHandlerContext ctx, ByteBuf frame) {
        int messageType = frame.getUnsignedByte(2);

        if (messageType == 0x03) {

            DeviceSession session = ctx.channel()
                    .attr(DeviceChannelAttr.SESSION_KEY)
                    .get();

            if (session != null && session.isAuthenticated()) {
                session.refreshActiveTime();
            }

            return;
        }

        byte[] data = new byte[frame.readableBytes()];

        frame.getBytes(frame.readerIndex(), data);

        processor.process(ctx, data);
    }
}