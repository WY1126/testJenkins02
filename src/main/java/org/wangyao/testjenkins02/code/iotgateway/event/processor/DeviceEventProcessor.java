package org.wangyao.testjenkins02.code.iotgateway.event.processor;

import io.netty.channel.ChannelHandlerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.config.DeviceChannelAttr;
import org.wangyao.testjenkins02.code.iotgateway.event.entity.DeviceEventMessage;
import org.wangyao.testjenkins02.code.iotgateway.event.parser.DeviceEventParser;
import org.wangyao.testjenkins02.code.iotgateway.event.service.ThingModelEventService;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;

import javax.annotation.Resource;

@Slf4j
@Component
public class DeviceEventProcessor {

    @Resource
    private DeviceEventParser eventParser;

    @Resource
    private ThingModelEventService thingModelEventService;

    /**
     * 处理设备事件
     *
     * @param ctx     Netty 上下文
     * @param payload 事件 Payload，不包含帧头和 CRC
     */
    public DeviceEventMessage process(ChannelHandlerContext ctx, byte[] payload) {

        DeviceSession session = ctx.channel()
                .attr(DeviceChannelAttr.SESSION_KEY)
                .get();

        if (session == null || !session.isAuthenticated()) {
            log.warn("未认证设备发送事件");
            return null;
        }

        String deviceId = session.getDeviceId();

        try {
            DeviceEventMessage event = eventParser.parse(deviceId, payload);

            log.info("设备事件解析成功，deviceId={}, eventId={}, eventCode={}", deviceId, event.getEventId(), event.getEventCode());
            boolean flag = thingModelEventService.handleEvent(event);
            return event;

        } catch (Exception e) {
            log.error("设备事件解析失败，deviceId={}", deviceId, e);
            throw e;
        }
    }
}