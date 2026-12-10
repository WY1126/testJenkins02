package org.wangyao.testjenkins02.code.iotgateway.processor;

import io.netty.channel.ChannelHandlerContext;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.config.DeviceChannelAttr;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;
import org.wangyao.testjenkins02.code.iotgateway.protocol.ProtocolFactory;
import org.wangyao.testjenkins02.code.iotgateway.protocol.ProtocolParser;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceMessageService;

/**
 *
 * @author WangYao
 * date: 2026/12/10/10:48
 * description:
 */
@Component
public class DeviceTelemetryProcessor {

    private final ProtocolFactory protocolFactory;
    private final DeviceMessageService messageService;
    private final DeviceChannelManager channelManager;

    public DeviceTelemetryProcessor(
            ProtocolFactory protocolFactory,
            DeviceMessageService messageService,
            DeviceChannelManager channelManager) {

        this.protocolFactory = protocolFactory;
        this.messageService = messageService;
        this.channelManager = channelManager;
    }

    public void process(ChannelHandlerContext ctx, byte[] rawData) {

        DeviceSession session = ctx.channel().attr(DeviceChannelAttr.SESSION_KEY).get();

        if (session == null || !session.isAuthenticated()) {
            ctx.close();
            return;
        }

        if (!channelManager.isCurrentSession(session)) {
            ctx.close();
            return;
        }

        try {
            ProtocolParser parser = protocolFactory.getParser(session.getProtocolType());

            DeviceTelemetry telemetry = parser.parse(rawData);

            messageService.process(session, telemetry);

        } catch (Exception e) {
            System.err.println(
                    "设备遥测处理失败：" + session.getDeviceId()
            );
            e.printStackTrace();
        }
    }
}