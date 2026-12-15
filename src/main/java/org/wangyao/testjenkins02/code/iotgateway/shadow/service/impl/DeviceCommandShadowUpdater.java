package org.wangyao.testjenkins02.code.iotgateway.shadow.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.command.entity.DeviceCommand;
import org.wangyao.testjenkins02.code.iotgateway.shadow.entity.DeviceShadow;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * ACK 成功后，将设备执行结果合并到设备影子。
 *
 * 注意：此类在调用方已经 WATCH 对应 shadowKey 后使用，
 * 由调用方统一执行 MULTI / EXEC。
 */
@Component
@RequiredArgsConstructor
public class DeviceCommandShadowUpdater {

    private final ObjectMapper objectMapper;

    public String updateReportedJson(
            RedisOperations operations,
            String shadowKey,
            DeviceCommand command) {

        String json = (String) operations.opsForValue().get(shadowKey);

        DeviceShadow shadow;

        if (json == null) {

            shadow = new DeviceShadow();
            shadow.setDeviceId(command.getDeviceId());
            shadow.setDesired(new HashMap<>());
            shadow.setReported(new HashMap<>());
            shadow.setVersion(0L);
            shadow.setDesiredVersion(0L);
            shadow.setReportedVersion(0L);

        } else {

            try {
                shadow = objectMapper.readValue(
                        json, DeviceShadow.class);
            } catch (Exception e) {
                throw new IllegalStateException("设备影子解析失败", e);
            }
        }

        // 兼容历史数据
        if (shadow.getDesired() == null) {
            shadow.setDesired(new HashMap<>());
        }

        if (shadow.getReported() == null) {
            shadow.setReported(new HashMap<>());
        }

        if (shadow.getVersion() == null) {
            shadow.setVersion(0L);
        }

        if (shadow.getReportedVersion() == null) {
            shadow.setReportedVersion(0L);
        }

        Long commandVersion = command.getShadowVersion();

        if (commandVersion == null) {
            throw new IllegalArgumentException("指令缺少 shadowVersion");
        }

        Long reportedVersion = shadow.getReportedVersion();

        /*
         * 防止旧指令 ACK 覆盖设备已经应用的新版本。
         *
         * 例如：
         * 已应用版本为 3，迟到的版本 2 ACK 不得回写 Reported。
         */
        if (commandVersion < reportedVersion) {
            return null;
        }

        Map<String, Object> params = command.getParams();

        if (params == null || params.isEmpty()) {
            throw new IllegalArgumentException("配置指令缺少执行参数");
        }

        Map<String, Object> reported =
                new HashMap<>(shadow.getReported());

        boolean changed = false;

        for (Map.Entry<String, Object> entry : params.entrySet()) {

            String property = entry.getKey();
            Object newValue = entry.getValue();

            if (!reported.containsKey(property)
                    || !Objects.equals(reported.get(property), newValue)) {

                reported.put(property, newValue);
                changed = true;
            }
        }

        boolean versionChanged = commandVersion > reportedVersion;

        if (changed || versionChanged) {

            shadow.setReported(reported);

            shadow.setReportedVersion(commandVersion);

            shadow.setVersion(shadow.getVersion() + 1);

            shadow.setUpdateTime(System.currentTimeMillis());

            try {
                return objectMapper.writeValueAsString(shadow);
            } catch (Exception e) {
                throw new IllegalStateException("设备影子序列化失败", e);
            }
        }

        return null;
    }
}