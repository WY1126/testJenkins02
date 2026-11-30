package org.wangyao.testjenkins02.code.netty;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.wangyao.testjenkins02.code.mqtt.DeviceMessage1;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapterFactory;
import org.wangyao.testjenkins02.code.mqtt.adapter.UavTcpProtocolAdapter;
import org.wangyao.testjenkins02.code.netty.service.DeviceMessageService;
import org.wangyao.testjenkins02.code.netty.service.impl.DeviceMessageServiceImpl;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 端到端链路：客户端发帧 -> 服务端收字节 -> 长度解码 -> 帧解析
 * -> 按协议选适配器 -> 解码成统一消息 -> 业务处理打印。
 */
class DeviceLinkE2ETest {

    @Test
    void fullChainFromClientFrameToServicePrint() throws Exception {
        // 1. 用真实组件装配服务端：真实适配器 + 记录型业务服务
        RecordingService recordingService = new RecordingService();
        ProtocolAdapterFactory factory = new ProtocolAdapterFactory(
                Collections.singletonList(new UavTcpProtocolAdapter()));
        DeviceChannelInitializer serverInitializer =
                new DeviceChannelInitializer(factory, recordingService);

        NettyDeviceServer server = new NettyDeviceServer(serverInitializer);
        server.start(0); // 临时端口，避免与本地服务冲突

        NettyLocalTestClient client = null;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream console = new ByteArrayOutputStream();

        try {
            System.setOut(new PrintStream(console, true, "UTF-8"));

            client = new NettyLocalTestClient("127.0.0.1", server.boundPort());
            ReflectionTestUtils.setField(
                    client, "deviceChannelInitializer", serverInitializer);
            client.start();

            // 2. 等待服务端业务层被调用
            assertTrue(recordingService.await(5, TimeUnit.SECONDS),
                    "服务端业务层在 5 秒内未被调用，链路中断");
        } finally {
            System.setOut(originalOut);
            if (client != null) {
                client.shutdown();
            }
            server.shutdown();

            // System.out 被重定向到 console，logback 日志也一并进入缓冲区。
            // 恢复后原样吐出，避免误以为 channelRead0 没有执行。
            originalOut.println("--- 链路测试期间捕获的输出 ---");
            originalOut.println(console.toString("UTF-8"));
            originalOut.println("--- 捕获输出结束 ---");
        }

        // 3. 断言链路各阶段的产物
        DeviceMessage1 message = recordingService.message.get();
        assertNotNull(message);
        assertEquals(1, message.getMessageType());
        assertArrayEquals(
                NettyLocalTestClient.TEST_PAYLOAD.getBytes(StandardCharsets.UTF_8),
                message.getPayload());

        String output = console.toString("UTF-8");
        assertTrue(output.contains("处理遥测消息"),
                "未捕获到业务处理打印，实际输出: " + output);
    }

    /** 委托给真实业务实现以保留打印，同时记录传入消息供断言 */
    private static class RecordingService implements DeviceMessageService {

        private final DeviceMessageService delegate =
                new DeviceMessageServiceImpl();
        private final CountDownLatch latch = new CountDownLatch(1);
        private final AtomicReference<DeviceMessage1> message =
                new AtomicReference<>();

        @Override
        public void handle(DeviceMessage1 message) {
            this.message.set(message);
            delegate.handle(message);
            latch.countDown();
        }

        boolean await(long timeout, TimeUnit unit) throws InterruptedException {
            return latch.await(timeout, unit);
        }
    }
}
