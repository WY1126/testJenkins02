package org.wangyao.testjenkins02.code.netty;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.wangyao.testjenkins02.code.mqtt.adapter.UavTcpProtocolAdapter;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapterFactory;
import org.wangyao.testjenkins02.code.netty.service.impl.DeviceMessageServiceImpl;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NettyLocalTestClientTest {

    @Test
    void clientSendsExpectedProtocolFrame() throws Exception {
        InetAddress loopback = InetAddress.getByName("127.0.0.1");

        try (ServerSocket serverSocket = new ServerSocket(0, 1, loopback)) {
            int port = serverSocket.getLocalPort();
            CompletableFuture<byte[]> received = new CompletableFuture<>();

            Thread acceptor = new Thread(() -> readOneFrame(serverSocket, received),
                    "netty-local-test-server");
            acceptor.setDaemon(true);
            acceptor.start();

            DeviceChannelInitializer initializer = new DeviceChannelInitializer(
                    new ProtocolAdapterFactory(
                            Collections.singletonList(new UavTcpProtocolAdapter())),
                    new DeviceMessageServiceImpl());

            NettyLocalTestClient client =
                    new NettyLocalTestClient("127.0.0.1", port);
            ReflectionTestUtils.setField(
                    client, "deviceChannelInitializer", initializer);

            try {
                client.start();
                byte[] frame = received.get(5, TimeUnit.SECONDS);

                ByteBuffer buffer = ByteBuffer.wrap(frame)
                        .order(ByteOrder.BIG_ENDIAN);
                assertEquals(0x55AA, buffer.getShort() & 0xFFFF);
                assertEquals(1, buffer.getShort() & 0xFFFF);
                int bodyLength = buffer.getInt();
                byte[] expectedPayload = NettyLocalTestClient.TEST_PAYLOAD
                        .getBytes(StandardCharsets.UTF_8);
                assertEquals(expectedPayload.length, bodyLength);
                assertEquals(8 + bodyLength, frame.length);

                byte[] payload = new byte[bodyLength];
                buffer.get(payload);
                assertEquals(NettyLocalTestClient.TEST_PAYLOAD,
                        new String(payload, StandardCharsets.UTF_8));
                assertTrue(buffer.remaining() == 0);
            } finally {
                client.shutdown();
            }
        }
    }

    private void readOneFrame(ServerSocket serverSocket,
                              CompletableFuture<byte[]> received) {
        try (Socket socket = serverSocket.accept()) {
            DataInputStream in = new DataInputStream(socket.getInputStream());

            byte[] header = new byte[8];
            in.readFully(header);
            int bodyLength = ByteBuffer.wrap(header)
                    .order(ByteOrder.BIG_ENDIAN).getInt(4);
            assertTrue(bodyLength >= 0 && bodyLength <= 1024 * 1024);

            byte[] payload = new byte[bodyLength];
            in.readFully(payload);

            byte[] frame = new byte[8 + bodyLength];
            System.arraycopy(header, 0, frame, 0, 8);
            System.arraycopy(payload, 0, frame, 8, bodyLength);
            received.complete(frame);
        } catch (IOException e) {
            received.completeExceptionally(e);
        }
    }
}
