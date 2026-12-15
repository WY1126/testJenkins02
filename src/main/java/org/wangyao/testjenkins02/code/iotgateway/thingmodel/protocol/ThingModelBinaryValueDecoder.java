package org.wangyao.testjenkins02.code.iotgateway.thingmodel.protocol;

import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProperty;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProtocolMapping;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class ThingModelBinaryValueDecoder {

    /**
     * 根据物模型映射读取一个属性
     */
    public Object decode(
            byte[] payload,
            ThingModelProtocolMapping mapping,
            ThingModelProperty property) {

        if (payload == null || mapping == null || property == null) {
            throw new IllegalArgumentException("解析参数不能为空");
        }

        // 上行数据不能写入只允许平台写入的属性
        if ("WRITE_ONLY".equals(property.getAccessMode())) {
            throw new IllegalArgumentException(
                    "属性不允许设备上报：" + property.getIdentifier());
        }

        int offset = mapping.getPayloadOffset();
        int length = mapping.getByteLength();

        if (offset < 0 || length <= 0
                || offset + length > payload.length) {
            throw new IllegalArgumentException(
                    "Payload 字段越界：" + property.getIdentifier());
        }

        // 1. 解析原始无符号整数
        long rawValue = readUnsigned(
                payload,
                offset,
                length,
                mapping.getWireDataType(),
                mapping.getByteOrder()
        );

        // 2. 单位转换
        BigDecimal scale = mapping.getScaleFactor() == null
                ? BigDecimal.ONE
                : mapping.getScaleFactor();

        BigDecimal addOffset = mapping.getAddOffset() == null
                ? BigDecimal.ZERO
                : mapping.getAddOffset();

        BigDecimal value = BigDecimal.valueOf(rawValue)
                .multiply(scale)
                .add(addOffset);

        // 3. 根据物模型数据类型转换
        Object result;

        switch (property.getDataType()) {

            case "INT":
                result = value.setScale(
                        0, RoundingMode.UNNECESSARY
                ).longValueExact();
                break;

            case "DECIMAL":
                result = value.stripTrailingZeros();
                break;

            default:
                throw new IllegalArgumentException(
                        "当前解析器暂不支持的数据类型："
                                + property.getDataType());
        }

        // 4. 校验物模型规定的最小值和最大值
        if (property.getMinValue() != null
                && value.compareTo(property.getMinValue()) < 0) {
            throw new IllegalArgumentException(
                    "属性低于最小值：" + property.getIdentifier());
        }

        if (property.getMaxValue() != null
                && value.compareTo(property.getMaxValue()) > 0) {
            throw new IllegalArgumentException(
                    "属性超过最大值：" + property.getIdentifier());
        }

        return result;
    }

    /**
     * 解析无符号整数
     */
    private long readUnsigned(
            byte[] data,
            int offset,
            int length,
            String wireType,
            String byteOrder) {

        int expectedLength;

        switch (wireType) {
            case "UINT8":
                expectedLength = 1;
                break;

            case "UINT16":
                expectedLength = 2;
                break;

            case "UINT32":
                expectedLength = 4;
                break;

            default:
                throw new IllegalArgumentException(
                        "不支持的协议数据类型：" + wireType);
        }

        if (length != expectedLength) {
            throw new IllegalArgumentException(
                    "协议字段长度与数据类型不匹配");
        }

        long result = 0L;

        if ("BIG_ENDIAN".equals(byteOrder)) {

            for (int i = 0; i < length; i++) {
                result = (result << 8)
                        | (data[offset + i] & 0xFFL);
            }

        } else if ("LITTLE_ENDIAN".equals(byteOrder)) {

            for (int i = length - 1; i >= 0; i--) {
                result = (result << 8)
                        | (data[offset + i] & 0xFFL);
            }

        } else {
            throw new IllegalArgumentException(
                    "不支持的字节序：" + byteOrder);
        }

        return result;
    }
}