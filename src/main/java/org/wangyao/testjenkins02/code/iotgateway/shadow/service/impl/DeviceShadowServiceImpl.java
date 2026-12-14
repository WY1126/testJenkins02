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
    public DeviceShadow updateReported(
            String deviceId,
            Map<String, Object> reported) {

        if (reported == null || reported.isEmpty()) {
            return getShadow(deviceId);
        }

        DeviceShadow shadow = getShadow(deviceId);

        Map<String, Object> currentReported =
                new HashMap<>(shadow.getReported());

        boolean changed = false;

        for (Map.Entry<String, Object> entry : reported.entrySet()) {

            String property = entry.getKey();
            Object newValue = entry.getValue();

            if (!currentReported.containsKey(property)
                    || !Objects.equals(
                    currentReported.get(property), newValue)) {

                currentReported.put(property, newValue);
                changed = true;
            }
        }

        if (!changed) {
            return shadow;
        }

        shadow.setReported(currentReported);

        // 只更新整个文档版本，不改变 Desired 版本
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

    @Override
    public DeviceShadow updateDesired(
            String deviceId,
            Map<String, Object> updates) {

        if (deviceId == null || deviceId.trim().isEmpty()) {
            throw new IllegalArgumentException("deviceId不能为空");
        }

        if (updates == null || updates.isEmpty()) {
            throw new IllegalArgumentException("配置不能为空");
        }

        // 暂时不支持 null 作为删除属性的语义
        for (Map.Entry<String, Object> entry : updates.entrySet()) {

            if (entry.getKey() == null || entry.getKey().trim().isEmpty()) {
                throw new IllegalArgumentException("属性名称不能为空");
            }

            if (entry.getValue() == null) {
                throw new IllegalArgumentException(
                        "属性值不能为null，如需删除属性应单独定义删除语义");
            }
        }

        // 获取现有影子，没有则创建空影子
        DeviceShadow shadow = getShadow(deviceId);

        Map<String, Object> desired = new HashMap<>(
                shadow.getDesired()
        );

        boolean changed = false;

        for (Map.Entry<String, Object> entry : updates.entrySet()) {

            String property = entry.getKey();
            Object newValue = entry.getValue();

            if (!desired.containsKey(property)
                    || !Objects.equals(desired.get(property), newValue)) {

                desired.put(property, newValue);
                changed = true;
            }
        }

        if (!changed) {
            return shadow;
        }

        // 更新期望状态
        shadow.setDesired(desired);

        // 总版本递增
        shadow.setVersion(shadow.getVersion() + 1);

        // Desired 专属版本递增
        shadow.setDesiredVersion(
                shadow.getDesiredVersion() + 1
        );

        shadow.setUpdateTime(System.currentTimeMillis());

        saveShadow(shadow);

        return shadow;
    }
}
