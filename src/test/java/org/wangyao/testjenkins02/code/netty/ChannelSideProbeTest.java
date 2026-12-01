package org.wangyao.testjenkins02.code.netty;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.wangyao.testjenkins02.code.mqtt.DeviceMessage1;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapterFactory;
import org.wangyao.testjenkins02.code.mqtt.adapter.UavTcpProtocolAdapter;
import org.wangyao.testjenkins02.code.netty.service.DeviceMessageService;
import org.wangyao.testjenkins02.code.netty.service.impl.DeviceMessageServiceImpl;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 诊断：channelRead0 到底在哪一侧触发，以及客户端收到回包后能否触发。
 * 两侧使用各自独立的 service 实例，避免"共用 initializer"导致无法区分。
 */
class ChannelSideProbeTest {

    @Test
    void withoutReply_onlyServerSideHandlesFrame() throws Exception {
        ProbeService serverService = new ProbeService("SERVER_SIDE");
        DeviceChannelInitializer serverInit =
                new DeviceChannelInitializer(factory(), serverService);
        NettyDeviceServer server = new NettyDeviceServer(serverInit);
        server.start(0);

        ProbeService clientService = new ProbeService("CLIENT_SIDE");
        DeviceChannelInitializer clientInit =
                new DeviceChannelInitializer(factory(), clientService);

        NettyLocalTestClient client = null;
        try {
            client = new NettyLocalTestClient("127.0.0.1", server.boundPort());
            ReflectionTestUtils.setField(client, "deviceChannelInitializer", clientInit);
            client.start();

            boolean serverHandled = serverService.await(3, TimeUnit.SECONDS);
            boolean clientHandled = clientService.await(1, TimeUnit.SECONDS);
            System.out.println("PROBE_A serverHandled=" + serverHandled
                    + " clientHandled=" + clientHandled);
            assertTrue(serverHandled, "服务端侧应触发 channelRead0");
            assertFalse(clientHandled, "服务端不回包时，客户端侧不应触发 channelRead0");
        } finally {
            if (client != null) {
                client.shutdown();
            }
            server.shutdown();
        }
    }

    @Test
    void withReply_clientSideHandlesFrameToo() throws Exception {
        InetAddress loopback = InetAddress.getByName("127.0.0.1");
        final ServerSocket serverSocket = new ServerSocket(0, 1, loopback);

        ProbeService clientService = new ProbeService("CLIENT_SIDE_WITH_REPLY");
        DeviceChannelInitializer clientInit =
                new DeviceChannelInitializer(factory(), clientService);

        Thread responder = new Thread(() -> {
            try (Socket socket = serverSocket.accept()) {
                DataInputStream in = new DataInputStream(socket.getInputStream());
                in.readUnsignedShort();          // magic
                in.readUnsignedShort();          // messageType
                int length = in.readInt();       // bodyLength
                in.readFully(new byte[length]);  // 丢弃请求 payload

                // 回一帧与客户端相同格式的合法协议帧
                DataOutputStream out = new DataOutputStream(socket.getOutputStream());
                byte[] reply = NettyLocalTestClient.TEST_PAYLOAD
                        .getBytes(StandardCharsets.UTF_8);
                out.writeShort(0x55AA);
                out.writeShort(1);
                out.writeInt(reply.length);
                out.write(reply);
                out.flush();
                Thread.sleep(500);
            } catch (Exception ignored) {
                // 测试收尾关闭 socket 时会抛异常，忽略
            }
        });
        responder.setDaemon(true);
        responder.start();

        NettyLocalTestClient client = null;
        try {
            client = new NettyLocalTestClient(
                    "127.0.0.1", serverSocket.getLocalPort());
            ReflectionTestUtils.setField(client, "deviceChannelInitializer", clientInit);
            client.start();

            boolean clientHandled = clientService.await(3, TimeUnit.SECONDS);
            System.out.println("PROBE_B clientHandled=" + clientHandled);
            assertTrue(clientHandled, "服务端回包后客户端 channelRead0 未触发");
        } finally {
            if (client != null) {
                client.shutdown();
            }
            serverSocket.close();
        }
    }

    private static ProtocolAdapterFactory factory() {
        return new ProtocolAdapterFactory(
                Collections.singletonList(new UavTcpProtocolAdapter()));
    }

    private static class ProbeService implements DeviceMessageService {
        private final String tag;
        private final CountDownLatch latch = new CountDownLatch(1);
        private final AtomicReference<DeviceMessage1> message = new AtomicReference<>();

        ProbeService(String tag) {
            this.tag = tag;
        }

        @Override
        public void handle(DeviceMessage1 message) {
            this.message.set(message);
            System.out.println("PROBE_HANDLED_BY=" + tag);
            new DeviceMessageServiceImpl().handle(message);
            latch.countDown();
        }

        boolean await(long timeout, TimeUnit unit) throws InterruptedException {
            return latch.await(timeout, unit);
        }
    }
}
