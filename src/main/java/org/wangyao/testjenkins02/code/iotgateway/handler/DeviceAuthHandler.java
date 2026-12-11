package org.wangyao.testjenkins02.code.iotgateway.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.netty.channel.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.config.DeviceChannelAttr;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceAuthService;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceStatusService;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:45
 * description:
 */
@Component
@ChannelHandler.Sharable
public class DeviceAuthHandler extends SimpleChannelInboundHandler<String> {

    private final ObjectMapper objectMapper;
    private final DeviceAuthService authService;
    private final DeviceChannelManager channelManager;
    private final DeviceStatusService deviceStatusService;

    public DeviceAuthHandler(ObjectMapper objectMapper, DeviceAuthService authService, DeviceChannelManager channelManager, DeviceStatusService deviceStatusService) {
        this.objectMapper = objectMapper;
        this.authService = authService;
        this.channelManager = channelManager;
        this.deviceStatusService = deviceStatusService;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String message) throws Exception {
        Channel channel = ctx.channel();
        System.out.println("收到消息：" + message);
        // 获取当前连接绑定的 Session
        DeviceSession currentSession = channel.attr(DeviceChannelAttr.SESSION_KEY).get();

        // 已认证连接：必须确认它仍然是当前有效连接
        if (currentSession != null) {
//            System.out.println("设备已认证，收到后续消息：" + message);
            if (!channelManager.isCurrentSession(currentSession)) {
                channel.close();
                return;
            }
            ctx.fireChannelRead(message);
            return;
        }

        // 尚未认证，只允许发送认证消息
        JsonNode json = objectMapper.readTree(message);

        String type = json.path("type").asText();

        if (!"auth".equals(type)) {
            System.out.println("请先进行设备认证" + message);
            sendAuthResponse(ctx, false, "请先进行设备认证");
            return;
        }

        String deviceId = json.path("deviceId").asText();
        String token = json.path("token").asText();

        if (deviceId.isEmpty() || token.isEmpty()) {
            sendAuthResponse(ctx, false, "认证参数不完整");
            return;
        }

        // 校验设备身份
//        boolean authenticated = authService.authenticate(deviceId, token);

        boolean authenticated = true;

        if (!authenticated) {
            sendAuthResponse(ctx, false, "设备认证失败");
            return;
        }

        String protocolType = "UAV_JSON_A";

        DeviceSession session = DeviceSession.builder()
                .deviceId(deviceId)
                .channel(ctx.channel())
                .protocolType(protocolType)
                .connectTime(System.currentTimeMillis())
                .lastActiveTime(System.currentTimeMillis())
                .authenticated(true)
                .build();

        // 先绑定 Channel
        channel.attr(DeviceChannelAttr.SESSION_KEY)
                .set(session);

        // 再注册设备连接
        channelManager.register(session);

        sendAuthResponse(ctx, true, "认证成功");

        System.out.println("设备认证成功：" + deviceId);
    }

    private void sendAuthResponse(ChannelHandlerContext ctx, boolean success, String message) {

        ObjectNode response = objectMapper.createObjectNode();

        response.put("type", "auth_response");
        response.put("success", success);
        response.put("message", message);

        String result = response.toString() + "\n";

        ChannelFuture future = ctx.writeAndFlush(result);

        if (!success) {
            future.addListener(ChannelFutureListener.CLOSE);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {

        DeviceSession session = ctx.channel().attr(DeviceChannelAttr.SESSION_KEY).get();
        if (session != null) {
            boolean removed = channelManager.unregister(session);
            if (removed) {
                deviceStatusService.markOffline(session.getDeviceId());
            }
        }
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
        ctx.close();
    }
}
