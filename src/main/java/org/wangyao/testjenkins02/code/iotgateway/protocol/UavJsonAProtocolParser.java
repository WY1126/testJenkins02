package org.wangyao.testjenkins02.code.iotgateway.protocol;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;

/**
 *
 * @author WangYao
 * date: 2026/12/09/17:04
 * description:
 */
@Component
public class UavJsonAProtocolParser implements ProtocolParser {

    private final ObjectMapper objectMapper;

    public UavJsonAProtocolParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String getProtocolType() {
        return "UAV_JSON_A";
    }

    @Override
    public DeviceTelemetry parse(byte[] data) {
        try {
            return objectMapper.readValue(
                    data,
                    DeviceTelemetry.class
            );
        } catch (Exception e) {
            throw new IllegalArgumentException("JSON A协议解析失败", e);
        }
    }
}