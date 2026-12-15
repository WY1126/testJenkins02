package org.wangyao.testjenkins02.code.iotgateway.thingmodel.protocol;

import org.junit.jupiter.api.Test;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProperty;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProtocolMapping;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 物模型动态属性解码测试：按协议映射从二进制 payload 解析出各属性值。
 */
class ThingModelPayloadParserTest {

    @Test
    public void testDynamicPropertyDecode() {

        byte[] payload = new byte[] {
                0x55,
                0x00, 0x00, 0x30, 0x39,
                0x67, 0x5A, 0x12, 0x00
        };

        // battery 映射
        ThingModelProtocolMapping batteryMapping = new ThingModelProtocolMapping();

        batteryMapping.setDirection("UPLINK");
        batteryMapping.setPayloadOffset(0);
        batteryMapping.setByteLength(1);
        batteryMapping.setWireDataType("UINT8");
        batteryMapping.setByteOrder("BIG_ENDIAN");
        batteryMapping.setScaleFactor(BigDecimal.ONE);

        ThingModelProperty battery =
                new ThingModelProperty();

        battery.setIdentifier("battery");
        battery.setDataType("INT");
        battery.setAccessMode("READ_ONLY");
        battery.setMinValue(BigDecimal.ZERO);
        battery.setMaxValue(BigDecimal.valueOf(100));

        // altitude 映射
        ThingModelProtocolMapping altitudeMapping =
                new ThingModelProtocolMapping();

        altitudeMapping.setDirection("UPLINK");
        altitudeMapping.setPayloadOffset(1);
        altitudeMapping.setByteLength(4);
        altitudeMapping.setWireDataType("UINT32");
        altitudeMapping.setByteOrder("BIG_ENDIAN");
        altitudeMapping.setScaleFactor(new BigDecimal("0.01"));

        ThingModelProperty altitude =
                new ThingModelProperty();

        altitude.setIdentifier("altitude");
        altitude.setDataType("DECIMAL");
        altitude.setAccessMode("READ_ONLY");
        altitude.setMinValue(BigDecimal.ZERO);
        altitude.setMaxValue(new BigDecimal("65535"));

        Map<Long, ThingModelProperty> propertyMap =
                new HashMap<>();

        batteryMapping.setPropertyId(1L);
        altitudeMapping.setPropertyId(2L);

        propertyMap.put(1L, battery);
        propertyMap.put(2L, altitude);

        List<ThingModelProtocolMapping> mappings = Arrays.asList(batteryMapping, altitudeMapping);

        ThingModelPayloadParser parser = new ThingModelPayloadParser(new ThingModelBinaryValueDecoder());

        Map<String, Object> result = parser.parse(payload, mappings, propertyMap);

        System.out.println(result);

        assertEquals(85L, result.get("battery"));

        assertEquals(new BigDecimal("123.45"), result.get("altitude"));
    }
}
