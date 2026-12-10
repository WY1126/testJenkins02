package org.wangyao.testjenkins02.code.netty;

/**
 *
 * @author WangYao
 * date: 2026/11/29/10:12
 * description:
 */

import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapterFactory;
import org.wangyao.testjenkins02.code.netty.service.DeviceMessageService;

@Component
public class DeviceChannelInitializer
        extends ChannelInitializer<SocketChannel> {

    private final ProtocolAdapterFactory adapterFactory;

    private final DeviceMessageService messageService;

    public DeviceChannelInitializer(
            ProtocolAdapterFactory adapterFactory,
            DeviceMessageService messageService) {

        this.adapterFactory = adapterFactory;
        this.messageService = messageService;
    }

    @Override
    protected void initChannel(SocketChannel ch) {

        ChannelPipeline pipeline = ch.pipeline();

        // TCP 粘包、半包处理
        pipeline.addLast(
                new LengthFieldBasedFrameDecoder(
                        1024 * 1024,
                        4,
                        4,
                        0,
                        0
                )
        );

        // 完整帧解析
        pipeline.addLast(new ProtocolFrameDecoder());

        // 每条连接创建独立 Handler
        pipeline.addLast(new DeviceMessageHandlerB(adapterFactory, messageService)
        );

        ch.attr(DeviceChannelAttributes.PROTOCOL).set("TCP-UAV-V1");
    }
}
