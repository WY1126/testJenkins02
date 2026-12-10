package org.wangyao.testjenkins02.code.iotgateway.protocol;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;

/**
 *
 * @author WangYao
 * date: 2026/12/09/17:05
 * description:
 */
@Component
public class UavJsonCProtocolParser implements ProtocolParser {

    private final ObjectMapper objectMapper;

    public UavJsonCProtocolParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String getProtocolType() {
        return "UAV_JSON_C";
    }

    @Override
    public DeviceTelemetry parse(byte[] data) {
        try {
//            JsonNode json = objectMapper.readTree(rawMessage);
            JsonNode json = objectMapper.readTree(data);

            DeviceTelemetry telemetry = new DeviceTelemetry();

            telemetry.setBattery(
                    json.get("power").asInt()
            );

            telemetry.setAltitude(
                    json.get("height").asDouble()
            );

            if (json.has("reportTime")) {
                telemetry.setReportTime(
                        json.get("reportTime").asLong()
                );
            }

            return telemetry;

        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "C厂商无人机遥测数据解析失败", e
            );
        }
    }
}