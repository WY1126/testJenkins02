
package org.wangyao.testjenkins02.code.iotgateway.server;

import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.bootstrap.ServerBootstrap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.handler.BinaryDeviceAuthHandler;
import org.wangyao.testjenkins02.code.iotgateway.handler.BinaryDeviceMessageHandler;
import org.wangyao.testjenkins02.code.iotgateway.handler.DeviceHeartbeatHandler;
import org.wangyao.testjenkins02.code.iotgateway.protocol.decode.UavBinaryFrameDecoder;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class NettyServer implements SmartLifecycle {

    @Resource
    private ServerBootstrap serverBootstrap;

    @Resource
    private EventLoopGroup bossGroup;

    @Resource
    private EventLoopGroup workerGroup;

    @Resource
    private BinaryDeviceAuthHandler binaryDeviceAuthHandler;

    @Resource
    private BinaryDeviceMessageHandler binaryDeviceMessageHandler;

    @Resource
    private DeviceHeartbeatHandler deviceHeartbeatHandler;

    @Resource
    private Integer nettyPort;

    private Channel serverChannel;

    private volatile boolean running = false;

    /**
     * 启动 Netty 服务
     */
    @Override
    public synchronized void start() {

        // 防止重复启动、重复绑定端口
        if (running && serverChannel != null && serverChannel.isActive()) {
            log.warn("Netty 服务已经启动，无需重复启动，端口：{}", nettyPort);
            return;
        }

        try {
            serverChannel = serverBootstrap
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ChannelPipeline pipeline = ch.pipeline();

                            // 读空闲检测，后续启用心跳时再打开
                             pipeline.addLast(new IdleStateHandler(
                                     20, 0, 0, TimeUnit.SECONDS));

                            pipeline.addLast(new UavBinaryFrameDecoder());
                            pipeline.addLast(binaryDeviceAuthHandler);
                            pipeline.addLast(binaryDeviceMessageHandler);

                            pipeline.addLast(deviceHeartbeatHandler);

                        }
                    })
                    .bind(nettyPort)
                    .sync()
                    .channel();

            running = true;

            log.info("Netty TCP Server 启动成功，端口：{}", nettyPort);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            serverChannel = null;
            running = false;
            throw new IllegalStateException("Netty 启动被中断", e);

        } catch (Exception e) {
            serverChannel = null;
            running = false;
            log.error("Netty TCP Server 启动失败，端口：{}", nettyPort, e);
            throw new IllegalStateException("Netty 启动失败", e);
        }
    }

    /**
     * 停止 Netty 服务
     */
    @Override
    public synchronized void stop() {

        running = false;

        try {
            if (serverChannel != null) {
                serverChannel.close().syncUninterruptibly();
                serverChannel = null;
            }

            bossGroup.shutdownGracefully().syncUninterruptibly();
            workerGroup.shutdownGracefully().syncUninterruptibly();

            log.info("Netty TCP Server 已停止");

        } catch (Exception e) {
            log.warn("Netty stop 过程异常", e);
        }
    }

    @Override
    public boolean isRunning() {
        return running
                && serverChannel != null
                && serverChannel.isActive();
    }

    @Override
    public boolean isAutoStartup() {
        return true;
    }

    @Override
    public int getPhase() {
        return 10;
    }
}
