package org.wangyao.testjenkins02.code.iotgateway.handler;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.command.service.DeviceCommandAckService;
import org.wangyao.testjenkins02.code.iotgateway.config.DeviceChannelAttr;
import org.wangyao.testjenkins02.code.iotgateway.event.entity.DeviceEventMessage;
import org.wangyao.testjenkins02.code.iotgateway.event.parser.DeviceEventParser;
import org.wangyao.testjenkins02.code.iotgateway.event.processor.DeviceEventProcessor;
import org.wangyao.testjenkins02.code.iotgateway.event.service.ThingModelEventService;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.processor.DeviceTelemetryProcessor;
import org.wangyao.testjenkins02.code.iotgateway.protocol.encode.DeviceEventAckEncoder;

import javax.annotation.Resource;

/**
 *
 * @author WangYao
 * date: 2026/12/10/09:38
 * description:
 */
@Component
@ChannelHandler.Sharable
@Slf4j
@AllArgsConstructor
public class BinaryDeviceMessageHandler
        extends SimpleChannelInboundHandler<ByteBuf> {

    private final DeviceTelemetryProcessor processor;

    private final DeviceCommandAckService ackService;

    private final DeviceEventParser deviceEventParser;

    private final DeviceEventProcessor deviceEventProcessor;


    private final ThingModelEventService thingModelEventService;

    private final DeviceEventAckEncoder deviceEventAckEncoder;


    private void handleAck(ChannelHandlerContext ctx, ByteBuf frame) {

        // 先假设 frame 已通过 Decoder 的 CRC 校验
        DeviceSession session = ctx.channel().attr(DeviceChannelAttr.SESSION_KEY).get();

        if (session == null || !session.isAuthenticated()) {
            log.warn("未认证设备发送 ACK");
            return;
        }

        // 帧结构：AA55 + type + length + payload + CRC
        int payloadLength = frame.getUnsignedByte(3);

        if (payloadLength != 5) {
            log.warn("ACK Payload 长度错误：{}", payloadLength);
            return;
        }

        long commandId = frame.getUnsignedInt(4);

        boolean success = frame.getUnsignedByte(8) == 0x01;

        ackService.handleAck(session, commandId, success);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, ByteBuf frame) {
        int messageType = frame.getUnsignedByte(2);

        System.out.println("messageType: " + messageType);
        // 心跳帧
        if (messageType == 0x03) {

            DeviceSession session = ctx.channel()
                    .attr(DeviceChannelAttr.SESSION_KEY)
                    .get();

            if (session != null && session.isAuthenticated()) {
                session.refreshActiveTime();
            }

            return;
        }

        // ack
        if (messageType == 0x05) {

            System.out.println("0x05");
            handleAck(ctx, frame);
            return;
        }

        // 事件帧
        if (messageType == 0x06) {

            System.out.println("0x06");
            byte[] payload = new byte[frame.readableBytes() - 6];

            frame.getBytes(frame.readerIndex() + 4, payload);

            deviceEventProcessor.process(ctx, payload);

            return;
        }


        // 设备事件
        if (messageType == 0x06) {

            System.out.println("0x06");
            byte[] payload = new byte[frame.readableBytes() - 6];

            DeviceEventMessage event = deviceEventProcessor.process(ctx, payload);

            if (event == null) {
                return;
            }

            boolean success = thingModelEventService.handleEvent(event);

            byte[] ack = deviceEventAckEncoder.encode(
                    event.getEventId(),
                    success
            );

            ctx.writeAndFlush(Unpooled.wrappedBuffer(ack));
            return;
        }

        byte[] data = new byte[frame.readableBytes()];

        frame.getBytes(frame.readerIndex(), data);

        processor.process(ctx, data);
    }
}