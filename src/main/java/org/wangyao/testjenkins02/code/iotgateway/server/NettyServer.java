package org.wangyao.testjenkins02.code.iotgateway.server;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.LineBasedFrameDecoder;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;
import io.netty.util.CharsetUtil;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.handler.BinaryDeviceAuthHandler;
import org.wangyao.testjenkins02.code.iotgateway.handler.BinaryDeviceMessageHandler;
import org.wangyao.testjenkins02.code.iotgateway.handler.DeviceAuthHandler;
import org.wangyao.testjenkins02.code.iotgateway.handler.DeviceMessageHandler;
import org.wangyao.testjenkins02.code.iotgateway.protocol.decode.UavBinaryFrameDecoder;

import javax.annotation.Resource;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:45
 * description:
 */
@Component
public class NettyServer implements SmartLifecycle {

    @Resource
    private ServerBootstrap serverBootstrap;

//    @Resource(name = "iotDeviceMessageHandler")
//    private DeviceMessageHandler deviceMessageHandler;

    @Resource
    private DeviceAuthHandler deviceAuthHandler;

    @Resource
    private BinaryDeviceAuthHandler binaryDeviceAuthHandler;

    @Resource
    private DeviceMessageHandler deviceMessageHandler;

//    @Resource
//    private UavBinaryFrameDecoder decoder;

    @Resource
    private BinaryDeviceMessageHandler binaryDeviceMessageHandler;

    @Resource
    private Integer nettyPort;

    private Channel serverChannel;

    private volatile boolean running = false;

    @Override
    public void start() {

        try {
            serverChannel = serverBootstrap.childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ChannelPipeline pipeline = ch.pipeline();
//                            // TCP 拆包：以换行符作为一条消息的结束
//                            pipeline.addLast(new LineBasedFrameDecoder(1024 * 1024));
//                            // 字节转字符串
//                            pipeline.addLast(new StringDecoder(CharsetUtil.UTF_8));
//                            // 业务处理
//                            pipeline.addLast(deviceMessageHandler);


//                            pipeline.addLast(new LineBasedFrameDecoder(1024 * 1024));

//                            pipeline.addLast(new StringDecoder(CharsetUtil.UTF_8));
                            pipeline.addLast(new UavBinaryFrameDecoder());


                            // 关键：负责将服务端返回的 String 编码成 ByteBuf
//                            pipeline.addLast(new StringEncoder(CharsetUtil.UTF_8));

                            // 设备身份认证
                            pipeline.addLast(binaryDeviceAuthHandler);

                            // 遥测消息处理
//                            pipeline.addLast(deviceMessageHandler);

                            pipeline.addLast(binaryDeviceMessageHandler);

                        }
                    })
                    .bind(nettyPort)
                    .sync()
                    .channel();

            running = true;

            System.out.println("Netty TCP Server 启动成功，端口：" + nettyPort);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Netty 启动失败", e);
        }
    }

    @Override
    public void stop() {

        running = false;

        if (serverChannel != null) {
            serverChannel.close().syncUninterruptibly();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean isAutoStartup() {
        return true;
    }
}