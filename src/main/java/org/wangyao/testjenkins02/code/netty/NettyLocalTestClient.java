package org.wangyao.testjenkins02.code.netty;

import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelOption;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@ConditionalOnProperty(name = "netty.local-test.enabled", havingValue = "true")
public class NettyLocalTestClient {

    static final String DEFAULT_HOST = "127.0.0.1";
    static final int DEFAULT_PORT = 10011;
    static final String TEST_PAYLOAD = "{\"deviceId\":\"TCP-UAV-V1\"}";

    @Resource
    private DeviceChannelInitializer deviceChannelInitializer;

    private final String host;
    private final int port;

    private NioEventLoopGroup workerGroup;

    private volatile ChannelFuture channelFuture;

    public NettyLocalTestClient() {
        this(DEFAULT_HOST, DEFAULT_PORT);
    }

    NettyLocalTestClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

//    @PostConstruct
    public void start() {
        // 单独起线程连接，避免阻塞 Spring Boot 启动
        Thread thread = new Thread(this::connect, "netty-local-test-client");
        thread.setDaemon(true);
        thread.start();
    }

    private void connect() {
        workerGroup = new NioEventLoopGroup(1);
        try {
            Bootstrap bootstrap = new Bootstrap();
            bootstrap.group(workerGroup)
                    .channel(NioSocketChannel.class)
                    .option(ChannelOption.SO_KEEPALIVE, true)
                    .handler(deviceChannelInitializer);

            channelFuture = bootstrap.connect(host, port).sync();
            log.info("连接本地服务 {}:{} 成功", host, port);

            // 发送符合自定义协议的测试帧：
            // magic(2) + messageType(2) + bodyLength(4) + payload
            byte[] payload = TEST_PAYLOAD.getBytes(StandardCharsets.UTF_8);
            byte[] frame = buildFrame(1, payload);

            channelFuture.channel()
                    .writeAndFlush(Unpooled.copiedBuffer(frame))
                    .sync();
            log.info("已发送测试消息，messageType=1, payload={}", TEST_PAYLOAD);

            // 等待服务端关闭连接
            channelFuture.channel().closeFuture().sync();
        } catch (Exception e) {
            log.error("连接本地Netty服务失败", e);
        } finally {
            shutdown();
        }
    }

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

    @PreDestroy
    public void shutdown() {
        if (channelFuture != null) {
            channelFuture.channel().close();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
    }
}
