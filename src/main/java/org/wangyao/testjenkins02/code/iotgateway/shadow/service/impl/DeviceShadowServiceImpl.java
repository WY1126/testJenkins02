package org.wangyao.testjenkins02.code.iotgateway.shadow.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.shadow.entity.DeviceShadow;
import org.wangyao.testjenkins02.code.iotgateway.shadow.service.DeviceShadowService;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 *
 * @author WangYao
 * date: 2026/12/13/17:31
 * description:
 */
@Service
public class DeviceShadowServiceImpl
        implements DeviceShadowService {

    private static final String SHADOW_KEY_PREFIX =
            "iot:device:shadow:";

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public DeviceShadow getShadow(String deviceId) {

        String key = SHADOW_KEY_PREFIX + deviceId;

        String json = stringRedisTemplate
                .opsForValue()
                .get(key);

        if (json == null) {
            return createEmptyShadow(deviceId);
        }

        try {
            return objectMapper.readValue(
                    json,
                    DeviceShadow.class
            );
        } catch (Exception e) {
            throw new RuntimeException("设备影子解析失败", e);
        }
    }

    @Override
    public DeviceShadow updateDesired(
            String deviceId,
            Map<String, Object> desired) {

        DeviceShadow shadow = getShadow(deviceId);

        shadow.getDesired().putAll(desired);

        shadow.setVersion(shadow.getVersion() + 1);

        shadow.setUpdateTime(System.currentTimeMillis());

        saveShadow(shadow);

        return shadow;
    }

    @Override
    public DeviceShadow updateReported(
            String deviceId,
            Map<String, Object> reported) {

        DeviceShadow shadow = getShadow(deviceId);

        shadow.getReported().putAll(reported);

        shadow.setVersion(shadow.getVersion() + 1);

        shadow.setUpdateTime(System.currentTimeMillis());

        saveShadow(shadow);

        return shadow;
    }

    @Override
    public Map<String, Object> calculateDelta(
            DeviceShadow shadow) {

        Map<String, Object> delta = new HashMap<>();

        Map<String, Object> desired = shadow.getDesired();

        Map<String, Object> reported = shadow.getReported();

        for (Map.Entry<String, Object> entry
                : desired.entrySet()) {

            String property = entry.getKey();

            Object desiredValue = entry.getValue();

            Object reportedValue = reported.get(property);

            if (!Objects.equals(desiredValue, reportedValue)) {
                delta.put(property, desiredValue);
            }
        }

        return delta;
    }

    private DeviceShadow createEmptyShadow(String deviceId) {

        DeviceShadow shadow = new DeviceShadow();

        shadow.setDeviceId(deviceId);
        shadow.setDesired(new HashMap<>());
        shadow.setReported(new HashMap<>());
        shadow.setVersion(0L);
        shadow.setUpdateTime(System.currentTimeMillis());

        return shadow;
    }

    private void saveShadow(DeviceShadow shadow) {

        try {
            String json = objectMapper.writeValueAsString(shadow);

            stringRedisTemplate.opsForValue().set(
                    SHADOW_KEY_PREFIX + shadow.getDeviceId(),
                    json
            );

        } catch (Exception e) {
            throw new RuntimeException("设备影子保存失败", e);
        }
    }
}
