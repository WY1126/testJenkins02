package org.wangyao.testjenkins02.code.iotgateway.thingmodel.protocol;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProperty;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProtocolMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ThingModelPayloadParser {

    private final ThingModelBinaryValueDecoder valueDecoder;

    /**
     * 动态解析设备上报属性
     *
     * @param payload Payload 原始数据
     * @param mappings 当前物模型的上行映射
     * @param properties propertyId -> 属性定义
     */
    public Map<String, Object> parse(
            byte[] payload,
            List<ThingModelProtocolMapping> mappings,
            Map<Long, ThingModelProperty> properties) {

        Map<String, Object> result = new HashMap<>();

        for (ThingModelProtocolMapping mapping : mappings) {

            if (!"UPLINK".equals(mapping.getDirection())) {
                continue;
            }

            ThingModelProperty property =
                    properties.get(mapping.getPropertyId());

            if (property == null) {
                throw new IllegalStateException(
                        "找不到属性定义，propertyId="
                                + mapping.getPropertyId());
            }

            Object value = valueDecoder.decode(
                    payload,
                    mapping,
                    property
            );

            result.put(property.getIdentifier(), value);
        }

        return result;
    }
}