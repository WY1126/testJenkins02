package org.wangyao.testjenkins02.code.netty;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelOption;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapterFactory;
import org.wangyao.testjenkins02.code.mqtt.adapter.UavTcpProtocolAdapter;
import org.wangyao.testjenkins02.code.netty.service.DeviceMessageService;
import org.wangyao.testjenkins02.code.netty.service.impl.DeviceMessageServiceImpl;

import javax.annotation.Resource;
import java.net.InetSocketAddress;
import java.util.Collections;
import java.util.concurrent.Executor;

/**
 * 真正跑业务链路的设备 TCP 服务端：
 * 字节流 -> 长度字段解码 -> 协议帧解析 -> 按协议选适配器
 * -> 解码成统一消息 -> 业务处理（打印）。
 */
public class NettyDeviceServer {

    private final DeviceChannelInitializer channelInitializer;

    private NioEventLoopGroup bossGroup;
    private NioEventLoopGroup workerGroup;
    private ChannelFuture serverFuture;

    public NettyDeviceServer(DeviceChannelInitializer channelInitializer) {
        this.channelInitializer = channelInitializer;
    }

    public void start(int port) throws InterruptedException {
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup(2);

        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .option(ChannelOption.SO_BACKLOG, 128)
                .childOption(ChannelOption.SO_KEEPALIVE, true)
                .childHandler(channelInitializer);

        serverFuture = bootstrap.bind("127.0.0.1", port).sync();
    }

    public int boundPort() {
        return ((InetSocketAddress) serverFuture.channel().localAddress()).getPort();
    }

    /** 供本地联调：阻塞直到服务端关闭 */
    public void awaitClose() throws InterruptedException {
        serverFuture.channel().closeFuture().sync();
    }

    public void shutdown() {
        if (serverFuture != null) {
            serverFuture.channel().close();
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
    }

    /** 本地联调入口：先跑这个，再跑开启开关的客户端应用 */
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 10011;

        ProtocolAdapterFactory factory = new ProtocolAdapterFactory(
                Collections.singletonList(new UavTcpProtocolAdapter()));
        DeviceMessageService messageService = new DeviceMessageServiceImpl();
        DeviceChannelInitializer initializer =
                new DeviceChannelInitializer(factory, messageService);

        NettyDeviceServer server = new NettyDeviceServer(initializer);
        server.start(port);
        System.out.println("设备服务端已监听 127.0.0.1:" + server.boundPort());
        server.awaitClose();
    }
}
