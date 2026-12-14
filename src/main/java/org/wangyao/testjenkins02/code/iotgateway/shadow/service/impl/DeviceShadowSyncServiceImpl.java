package org.wangyao.testjenkins02.code.iotgateway.shadow.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.command.entity.DeviceCommand;
import org.wangyao.testjenkins02.code.iotgateway.command.service.DeviceCommandService;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.shadow.entity.DeviceShadow;
import org.wangyao.testjenkins02.code.iotgateway.shadow.service.DeviceShadowService;
import org.wangyao.testjenkins02.code.iotgateway.shadow.service.DeviceShadowSyncService;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceShadowSyncServiceImpl implements DeviceShadowSyncService {

    private final DeviceShadowService shadowService;

    private final DeviceCommandService commandService;

    private final DeviceChannelManager channelManager;

    private final StringRedisTemplate redisTemplate;

    /**
     * Redis 指令ID自增键
     */
    private static final String COMMAND_ID_KEY = "iot:command:id:sequence";

    /**
     * 当前二进制配置协议支持的最大高度范围
     */
    private static final long MAX_ALTITUDE = 65535L;

    @Override
    public void syncDevice(String deviceId) {

        log.info("开始同步设备影子，deviceId={}", deviceId);

        // 1. 检查设备当前连接
        DeviceSession session = channelManager.getSession(deviceId);

        if (session == null
                || session.getChannel() == null
                || !session.getChannel().isActive()
                || !session.isAuthenticated()
                || !channelManager.isCurrentSession(session)) {

            log.warn("设备当前不在线，取消影子同步，deviceId={}", deviceId);
            return;
        }

        // 2. 获取设备影子
        DeviceShadow shadow = shadowService.getShadow(deviceId);

        if (shadow == null) {
            log.info("设备不存在影子配置，deviceId={}", deviceId);
            return;
        }

        // 3. 计算配置差异
        Map<String, Object> delta = shadowService.calculateDelta(shadow);

        if (delta == null || delta.isEmpty()) {

            log.info("设备配置已同步，无需下发，deviceId={}", deviceId);

            return;
        }

        log.info("设备存在待同步配置，deviceId={}, delta={}", deviceId, delta);

        // 4. 检查当前二进制协议支持的属性
        Set<String> unsupportedProperties = new HashSet<>(delta.keySet());

        unsupportedProperties.remove("maxAltitude");

        if (!unsupportedProperties.isEmpty()) {
            log.warn("当前二进制协议暂不支持以下影子属性，deviceId={}, properties={}",
                    deviceId, unsupportedProperties);
        }

        if (!delta.containsKey("maxAltitude")) {
            log.warn("Delta中没有当前协议支持的配置，deviceId={}",
                    deviceId);
            return;
        }

        // 5. 获取最大飞行高度
        int maxAltitude;

        try {
            maxAltitude = parseMaxAltitude(delta.get("maxAltitude")
            );
        } catch (Exception e) {
            log.error("最大飞行高度配置非法，deviceId={}",
                    deviceId, e);
            return;
        }

        // 6. 获取 Desired 版本
        Long desiredVersion = shadow.getDesiredVersion();

        if (desiredVersion == null
                || desiredVersion < 0
                || desiredVersion > 0xFFFFFFFFL) {

            log.error("设备 Desired 版本非法，deviceId={}, version={}",
                    deviceId, desiredVersion);
            return;
        }

        // 7. 生成唯一指令ID
        String commandId = generateCommandId();

        // 8. 构建配置参数
        Map<String, Object> params = new HashMap<>();
        params.put("maxAltitude", maxAltitude);

        DeviceCommand command = DeviceCommand.builder()
                .commandId(commandId)
                .deviceId(deviceId)
                .commandType("UPDATE_CONFIG")
                .shadowVersion(desiredVersion)
                .params(params)
                .createTime(System.currentTimeMillis())
                .build();

        log.info("准备同步设备配置，deviceId={}, commandId={}, version={}, maxAltitude={}",
                deviceId,
                commandId,
                desiredVersion,
                maxAltitude);

        // 9. 通过现有指令服务发送
        boolean result = commandService.sendCommand(command);

        if (result) {

            log.info("设备影子配置同步指令已提交，deviceId={}, commandId={}",
                    deviceId, commandId);

        } else {

            log.warn("设备影子配置同步指令提交失败，deviceId={}, commandId={}",
                    deviceId, commandId);
        }
    }

    /**
     * 生成32位无符号 commandId
     */
    private String generateCommandId() {

        Long id = redisTemplate.opsForValue()
                .increment(COMMAND_ID_KEY);

        if (id == null || id <= 0 || id > 0xFFFFFFFFL) {
            throw new IllegalStateException(
                    "设备指令ID超出32位无符号整数范围");
        }

        return String.valueOf(id);
    }

    /**
     * 校验最大飞行高度
     */
    private int parseMaxAltitude(Object value) {

        if (!(value instanceof Number)) {
            throw new IllegalArgumentException(
                    "maxAltitude必须为数字");
        }

        long altitude = new BigDecimal(
                value.toString()
        ).longValueExact();

        if (altitude < 0 || altitude > MAX_ALTITUDE) {
            throw new IllegalArgumentException(
                    "maxAltitude必须在0到65535之间");
        }

        return (int) altitude;
    }
}