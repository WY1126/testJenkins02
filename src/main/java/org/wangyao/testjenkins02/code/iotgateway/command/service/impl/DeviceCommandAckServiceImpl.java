package org.wangyao.testjenkins02.code.iotgateway.command.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.command.entity.DeviceCommand;
import org.wangyao.testjenkins02.code.iotgateway.command.enums.DeviceCommandStatus;
import org.wangyao.testjenkins02.code.iotgateway.command.service.DeviceCommandAckService;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceCommandAckServiceImpl
        implements DeviceCommandAckService {

    private static final String KEY_PREFIX = "iot:command:";

    private static final int MAX_CAS_RETRY = 3;

    private final StringRedisTemplate redisTemplate;

    private final ObjectMapper objectMapper;

    private final DeviceChannelManager channelManager;

    @Override
    public void handleAck(
            DeviceSession session,
            long commandId,
            boolean success) {

        // 1. 校验设备连接
        if (session == null
                || !session.isAuthenticated()
                || !channelManager.isCurrentSession(session)) {

            log.warn("无效设备连接，拒绝处理 ACK");
            return;
        }

        // 2. 校验 commandId 范围
        if (commandId < 0 || commandId > 0xFFFFFFFFL) {
            log.warn("非法 commandId：{}", commandId);
            return;
        }

        String key = KEY_PREFIX + commandId;

        // 3. 使用 WATCH + MULTI 原子更新
        AckUpdateResult result = null;

        for (int i = 0; i < MAX_CAS_RETRY; i++) {

            result = updateAckAtomically(
                    key,
                    session.getDeviceId(),
                    success
            );

            // 只有并发冲突时才重新尝试
            if (result != AckUpdateResult.CONFLICT) {
                break;
            }
        }

        // 4. 处理结果
        if (result == AckUpdateResult.UPDATED) {

            DeviceCommandStatus status = success
                    ? DeviceCommandStatus.ACK_SUCCESS
                    : DeviceCommandStatus.ACK_FAILED;

            log.info("指令 ACK 处理完成，commandId={}, status={}",
                    commandId, status);

        } else if (result == AckUpdateResult.NOT_FOUND) {

            log.warn("找不到待确认指令，commandId={}", commandId);

        } else if (result == AckUpdateResult.DEVICE_MISMATCH) {

            log.warn("ACK 设备身份不匹配，commandId={}", commandId);

        } else if (result == AckUpdateResult.INVALID_STATUS) {

            log.warn("指令当前状态不允许处理 ACK，commandId={}",
                    commandId);

        } else if (result == AckUpdateResult.CONFLICT) {

            log.error("ACK 更新发生多次并发冲突，commandId={}",
                    commandId);
        }
    }

    /**
     * 使用 WATCH + MULTI 原子更新 ACK 状态
     */
    private AckUpdateResult updateAckAtomically(
            String key,
            String deviceId,
            boolean success) {

        return redisTemplate.execute(new SessionCallback<AckUpdateResult>() {

            @Override
            public AckUpdateResult execute(
                    RedisOperations operations) throws DataAccessException {

                // 1. 监视 Redis Key
                operations.watch(key);

                // 2. 读取指令
                String json = (String) operations.opsForValue().get(key);

                if (json == null) {
                    operations.unwatch();
                    return AckUpdateResult.NOT_FOUND;
                }

                DeviceCommand command;

                try {
                    command = objectMapper.readValue(
                            json,
                            DeviceCommand.class
                    );
                } catch (Exception e) {
                    operations.unwatch();
                    throw new IllegalStateException("指令 JSON 解析失败", e);
                }

                // 3. 校验设备身份
                if (!Objects.equals(deviceId, command.getDeviceId())) {
                    operations.unwatch();
                    return AckUpdateResult.DEVICE_MISMATCH;
                }

                // 4. 只有 SENT 状态允许接收 ACK
                if (command.getStatus() != DeviceCommandStatus.SENT) {
                    operations.unwatch();
                    return AckUpdateResult.INVALID_STATUS;
                }

                // 5. 修改指令状态
                if (success) {
                    command.setStatus(DeviceCommandStatus.ACK_SUCCESS);
                    command.setResultMessage("设备执行成功");
                } else {
                    command.setStatus(DeviceCommandStatus.ACK_FAILED);
                    command.setResultMessage("设备执行失败");
                }

                try {
                    String updatedJson = objectMapper.writeValueAsString(command);

                    // 6. 开启 Redis 事务
                    operations.multi();

                    // 7. 写入更新后的指令
                    operations.opsForValue().set(
                            key,
                            updatedJson,
                            24,
                            TimeUnit.HOURS
                    );

                    // 8. 提交事务
                    List<Object> execResult = operations.exec();

                    // null 表示 WATCH 冲突，事务未成功执行
                    if (execResult == null) {
                        return AckUpdateResult.CONFLICT;
                    }

                    return AckUpdateResult.UPDATED;

                } catch (Exception e) {
                    operations.discard();
                    throw new IllegalStateException("更新 ACK 状态失败", e);
                }
            }
        });
    }

    private enum AckUpdateResult {
        UPDATED,
        NOT_FOUND,
        DEVICE_MISMATCH,
        INVALID_STATUS,
        CONFLICT
    }
}