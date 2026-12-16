package org.wangyao.testjenkins02.code.iotgateway.handler;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.config.DeviceChannelAttr;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceInfo;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceAuthService;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceStatusService;
import org.wangyao.testjenkins02.code.iotgateway.shadow.service.DeviceShadowSyncService;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ScheduledExecutorService;

/**
 *
 * @author WangYao
 * date: 2026/12/10/14:58
 * description:
 */
@Component
@ChannelHandler.Sharable
@Slf4j
public class BinaryDeviceAuthHandler extends SimpleChannelInboundHandler<ByteBuf> {

    private static final int AUTH_TYPE = 0x00;
    private static final int TELEMETRY_TYPE = 0x01;

    private static final int HEART_TYPE = 0x03;

    private static final int COMMAND_TYPE = 0x05;

    private static final int EVENT_TYPE = 0x06;


    private final DeviceAuthService authService;
    private final DeviceChannelManager channelManager;

    private final DeviceStatusService deviceStatusService;

    private final DeviceShadowSyncService shadowSyncService;

    private final ScheduledExecutorService shadowSyncExecutor;

    public BinaryDeviceAuthHandler(
            DeviceAuthService authService,
            DeviceChannelManager channelManager, DeviceStatusService deviceStatusService, DeviceShadowSyncService shadowSyncService, ScheduledExecutorService shadowSyncExecutor) {
        this.authService = authService;
        this.channelManager = channelManager;
        this.deviceStatusService = deviceStatusService;
        this.shadowSyncService = shadowSyncService;
        this.shadowSyncExecutor = shadowSyncExecutor;
    }

    @Override
    protected void channelRead0(
            ChannelHandlerContext ctx,
            ByteBuf frame) {

        DeviceSession session = ctx.channel().attr(DeviceChannelAttr.SESSION_KEY).get();

        // 已认证：校验当前连接，再把遥测帧交给下一个 Handler
        if (session != null) {

            if (!channelManager.isCurrentSession(session)) {
                ctx.close();
                return;
            }

            int messageType = frame.getUnsignedByte(
                    frame.readerIndex() + 2
            );

            if (messageType != TELEMETRY_TYPE && messageType != HEART_TYPE && messageType != COMMAND_TYPE  && messageType != EVENT_TYPE ) {
                ctx.close();
                return;
            }

            session.setLastActiveTime(System.currentTimeMillis());

            // 非常重要：必须 retain，否则当前 Handler 返回后 ByteBuf 会被自动释放
            ctx.fireChannelRead(frame.retain());
            return;
        }

        // 未认证：第一帧必须是认证帧
        try {
            byte[] data = new byte[frame.readableBytes()];
            frame.getBytes(frame.readerIndex(), data);

            DeviceInfo deviceInfo = parseAndAuthenticate(data);

            if (deviceInfo == null) {
                sendAuthResponse(ctx, false);
                ctx.close();
                return;
            }

//            // 确认设备登记的协议与当前二进制端口匹配
//            if (!"UAV_BINARY_B".equals(deviceInfo.getProtocolType())) {
//                sendAuthResponse(ctx, false);
//                ctx.close();
//                return;
//            }


            DeviceSession newSession = DeviceSession.builder()
                    .deviceId(deviceInfo.getDeviceId())
                    .protocolType(deviceInfo.getProtocolType())
                    .channel(ctx.channel())
                    .connectTime(System.currentTimeMillis())
                    .lastActiveTime(System.currentTimeMillis())
                    .authenticated(true)
                    .build();

            ctx.channel().attr(DeviceChannelAttr.SESSION_KEY).set(newSession);

            channelManager.register(newSession);

            sendAuthResponse(ctx, true).addListener(future -> {

                if (!future.isSuccess()) {

                    log.error("认证响应发送失败，deviceId={}",
                            deviceInfo.getDeviceId(),
                            future.cause());

                    ctx.close();
                    return;
                }

                log.info("设备认证完成，准备触发影子同步，deviceId={}",
                        deviceInfo.getDeviceId());

                // 不能在 Netty EventLoop 中执行 Redis 和业务查询
                shadowSyncExecutor.execute(() -> {

                    try {

                        // 再次确认该连接仍然是设备当前连接
                        if (!channelManager.isCurrentSession(newSession)) {
                            log.warn("设备连接已被替换，取消影子同步，deviceId={}",
                                    deviceInfo.getDeviceId());
                            return;
                        }

                        shadowSyncService.syncDevice(
                                deviceInfo.getDeviceId()
                        );

                    } catch (Exception e) {

                        log.error("设备上线影子同步异常，deviceId={}",
                                deviceInfo.getDeviceId(), e);
                    }
                });
            });

            System.out.println(
                    "二进制设备认证成功：" + deviceInfo.getDeviceId()
            );

        } catch (Exception e) {
            System.err.println("二进制设备认证失败：" + e.getMessage());
            sendAuthResponse(ctx, false);
            ctx.close();
        }
    }

    /**
     * 解析认证帧并调用统一认证服务
     */
    private DeviceInfo parseAndAuthenticate(byte[] data) {

        if (data.length < 8) {
            throw new IllegalArgumentException("认证帧长度不足");
        }

        // 帧头
        if ((data[0] & 0xFF) != 0xAA || (data[1] & 0xFF) != 0x55) {
            throw new IllegalArgumentException("帧头错误");
        }

        // 消息类型
        if ((data[2] & 0xFF) != AUTH_TYPE) {
            throw new IllegalArgumentException("首帧必须是认证帧");
        }

        int payloadLength = data[3] & 0xFF;

        if (data.length != 4 + payloadLength + 2) {
            throw new IllegalArgumentException("认证帧长度错误");
        }

        // CRC 校验
        int expectedCrc = ((data[data.length - 2] & 0xFF) << 8) | (data[data.length - 1] & 0xFF);

        int actualCrc = crc16(data, 0, data.length - 2);

        if (expectedCrc != actualCrc) {
            throw new IllegalArgumentException("认证帧 CRC 校验失败");
        }

        // Payload: idLength + deviceId + tokenLength + token
        int index = 4;

        int deviceIdLength = data[index++] & 0xFF;

        if (deviceIdLength == 0 || index + deviceIdLength + 1 > data.length - 2) {
            throw new IllegalArgumentException("deviceId 长度错误");
        }

        String deviceId = new String(data, index, deviceIdLength, StandardCharsets.UTF_8);

        index += deviceIdLength;

        int tokenLength = data[index++] & 0xFF;

        if (tokenLength == 0 || index + tokenLength != data.length - 2) {
            throw new IllegalArgumentException("token 长度错误");
        }

        String token = new String(data, index, tokenLength, StandardCharsets.UTF_8);

        // 调用统一认证服务
        return authService.authenticate(deviceId, token);
    }

    /**
     * 返回二进制认证响应
     * 消息类型 02，Payload 1 字节：01 成功，00 失败
     */
    private ChannelFuture sendAuthResponse(
            ChannelHandlerContext ctx,
            boolean success) {

        byte[] frame = new byte[7];

        frame[0] = (byte) 0xAA;
        frame[1] = (byte) 0x55;
        frame[2] = 0x02;
        frame[3] = 0x01;
        frame[4] = (byte) (success ? 1 : 0);

        int crc = crc16(frame, 0, 5);

        frame[5] = (byte) (crc >> 8);
        frame[6] = (byte) crc;

        return ctx.writeAndFlush(
                Unpooled.wrappedBuffer(frame)
        );
    }

    private int crc16(byte[] data, int offset, int length) {

        int crc = 0xFFFF;

        for (int i = offset; i < offset + length; i++) {
            crc ^= (data[i] & 0xFF) << 8;

            for (int j = 0; j < 8; j++) {
                if ((crc & 0x8000) != 0) {
                    crc = ((crc << 1) ^ 0x1021) & 0xFFFF;
                } else {
                    crc = (crc << 1) & 0xFFFF;
                }
            }
        }

        return crc;
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {

        DeviceSession session =
                ctx.channel().attr(DeviceChannelAttr.SESSION_KEY).get();

        log.warn("设备连接断开，deviceId={}, channelId={}, active={}",
                session == null ? null : session.getDeviceId(),
                ctx.channel().id(),
                ctx.channel().isActive());

        if (session != null) {

            boolean removed = channelManager.unregister(session);

            log.info("设备注销结果：deviceId={}, removed={}",
                    session.getDeviceId(), removed);

            if (removed) {
                deviceStatusService.markOffline(session.getDeviceId());
            }
        }

        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(
            ChannelHandlerContext ctx,
            Throwable cause) {

        cause.printStackTrace();
        ctx.close();
    }
}