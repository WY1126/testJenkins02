package org.wangyao.testjenkins02.code.iotgateway.processor;

import io.netty.channel.ChannelHandlerContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.config.DeviceChannelAttr;
import org.wangyao.testjenkins02.code.iotgateway.config.ThingModelMappingCache;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceModelBinding;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;
import org.wangyao.testjenkins02.code.iotgateway.model.dto.BinaryMessage;
import org.wangyao.testjenkins02.code.iotgateway.protocol.ProtocolFactory;
import org.wangyao.testjenkins02.code.iotgateway.protocol.ProtocolParser;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceMessageService;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceModelBindingService;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceStatusService;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProperty;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProtocolMapping;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.mapper.ThingModelPropertyMapper;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.protocol.ThingModelPayloadParser;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 *
 * @author WangYao
 * date: 2026/12/10/10:48
 * description:  dfsfdfdf
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DeviceTelemetryProcessor {

    private final DeviceModelBindingService bindingService;

    private final ThingModelMappingCache mappingCache;

    private final ThingModelPayloadParser payloadParser;

    private final DeviceStatusService deviceStatusService;

    private final ThingModelPropertyMapper propertyMapper;

    public void process(ChannelHandlerContext ctx, byte[] frame) {

        DeviceSession session = ctx.channel()
                .attr(DeviceChannelAttr.SESSION_KEY)
                .get();

        if (session == null || !session.isAuthenticated()) {
            log.warn("未认证设备发送遥测");
            return;
        }

        try {
            // 1. 解析完整帧
            BinaryMessage message = parseFrame(frame);

            // 当前只处理遥测消息
            if (message.getMessageType() != 0x01) {
                log.debug("忽略非遥测消息，type={}",
                        message.getMessageType());
                return;
            }

            // 2. 获取设备物模型绑定关系
            DeviceModelBinding binding =
                    bindingService.getBinding(session.getDeviceId());

            if (binding == null || binding.getThingModelId() == null) {
                log.warn("设备没有绑定物模型，deviceId={}",
                        session.getDeviceId());
                return;
            }

            // 3. 查询缓存中的协议映射
            List<ThingModelProtocolMapping> mappings =
                    mappingCache.getMappings(
                            binding.getThingModelId(),
                            "UPLINK",
                            message.getMessageType()
                    );

            if (mappings == null || mappings.isEmpty()) {
                log.warn("没有找到物模型协议映射，deviceId={}, modelId={}",
                        session.getDeviceId(),
                        binding.getThingModelId());
                return;
            }

            // 4. 获取映射涉及的属性定义
            Map<Long, ThingModelProperty> propertyMap =
                    propertyMapper.selectByIds(
                            mappings.stream()
                                    .map(ThingModelProtocolMapping::getPropertyId)
                                    .collect(Collectors.toList())
                    ).stream().collect(Collectors.toMap(
                            ThingModelProperty::getId,
                            Function.identity()
                    ));

            // 5. 动态解析 Payload
            Map<String, Object> properties =
                    payloadParser.parse(
                            message.getPayload(),
                            mappings,
                            propertyMap
                    );

            // 6. 属性合法性校验
            validateProperties(properties, mappings, propertyMap);

            // 7. 解析协议时间元数据
            long reportTime = parseReportTime(message.getPayload());

            // 8. 更新设备状态
            deviceStatusService.updateTelemetry(
                    session.getDeviceId(),
                    properties,
                    reportTime
            );

            log.info("物模型遥测解析成功，deviceId={}, properties={}",
                    session.getDeviceId(), properties);

        } catch (Exception e) {
            log.error("设备遥测处理失败，deviceId={}",
                    session.getDeviceId(), e);
        }
    }

    private BinaryMessage parseFrame(byte[] frame) {

        if (frame == null || frame.length < 6) {
            throw new IllegalArgumentException("二进制帧长度不足");
        }

        if ((frame[0] & 0xFF) != 0xAA
                || (frame[1] & 0xFF) != 0x55) {
            throw new IllegalArgumentException("帧头错误");
        }

        int messageType = frame[2] & 0xFF;
        int payloadLength = frame[3] & 0xFF;

        if (frame.length != 4 + payloadLength + 2) {
            throw new IllegalArgumentException("帧长度不匹配");
        }

        // Decoder 已经完成 CRC 校验。
        // 这里只提取 Payload，不重复计算 CRC。
        byte[] payload = Arrays.copyOfRange(
                frame, 4, 4 + payloadLength
        );

        BinaryMessage message = new BinaryMessage();
        message.setMessageType(messageType);
        message.setPayload(payload);

        return message;
    }

    private long parseReportTime(byte[] payload) {

        if (payload.length < 9) {
            throw new IllegalArgumentException("遥测 Payload 长度不足");
        }

        return ((payload[5] & 0xFFL) << 24)
                | ((payload[6] & 0xFFL) << 16)
                | ((payload[7] & 0xFFL) << 8)
                | (payload[8] & 0xFFL);
    }

    private void validateProperties(
            Map<String, Object> properties,
            List<ThingModelProtocolMapping> mappings,
            Map<Long, ThingModelProperty> propertyMap) {

        for (ThingModelProtocolMapping mapping : mappings) {

            ThingModelProperty property =
                    propertyMap.get(mapping.getPropertyId());

            if (property == null) {
                throw new IllegalStateException(
                        "物模型属性不存在，propertyId="
                                + mapping.getPropertyId()
                );
            }

            Object value = properties.get(property.getIdentifier());

            if (value == null) {
                continue;
            }

            // 这里继续补充 INT / DECIMAL 类型和 min/max 校验。
            // 不要直接把数据库中的任意值写入 Redis。
        }
    }
}