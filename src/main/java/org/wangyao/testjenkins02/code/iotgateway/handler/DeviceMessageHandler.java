package org.wangyao.testjenkins02.code.iotgateway.handler;

import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.processor.DeviceTelemetryProcessor;

import java.nio.charset.StandardCharsets;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:45
 * description:
 */
@Component
@ChannelHandler.Sharable
public class DeviceMessageHandler extends SimpleChannelInboundHandler<String> {

    private final DeviceTelemetryProcessor processor;

    public DeviceMessageHandler(DeviceTelemetryProcessor processor) {
        this.processor = processor;
    }

    @Override
    protected void channelRead0(
            ChannelHandlerContext ctx,
            String message) {

        processor.process(ctx, message.getBytes(StandardCharsets.UTF_8));
    }
}