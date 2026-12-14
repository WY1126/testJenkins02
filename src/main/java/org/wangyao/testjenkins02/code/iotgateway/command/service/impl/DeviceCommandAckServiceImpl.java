package org.wangyao.testjenkins02.code.iotgateway.command.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.command.entity.DeviceCommand;
import org.wangyao.testjenkins02.code.iotgateway.command.enums.DeviceCommandStatus;
import org.wangyao.testjenkins02.code.iotgateway.command.service.DeviceCommandAckService;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;

import java.util.concurrent.TimeUnit;

/**
 *
 * @author WangYao
 * date: 2026/12/13/20:36
 * description:
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceCommandAckServiceImpl implements DeviceCommandAckService {

    private static final String KEY_PREFIX = "iot:command:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final DeviceChannelManager channelManager;

    @Override
    public void handleAck(
            DeviceSession session,
            long commandId,
            boolean success) {

        if (session == null || !channelManager.isCurrentSession(session)) {
            log.warn("无效设备连接，拒绝处理 ACK");
            return;
        }

        String key = KEY_PREFIX + commandId;

        try {
            String json = redisTemplate.opsForValue().get(key);

            if (json == null) {
                log.warn("找不到待确认指令，commandId={}", commandId);
                return;
            }

            DeviceCommand command = objectMapper.readValue(
                    json,
                    DeviceCommand.class
            );

            // 校验 ACK 是否属于当前设备
            if (!session.getDeviceId().equals(command.getDeviceId())) {
                log.warn("ACK设备身份不匹配，commandId={}", commandId);
                return;
            }

            // 已经处理过的 ACK 不重复处理
            if (command.getStatus() == DeviceCommandStatus.ACK_SUCCESS
                    || command.getStatus() == DeviceCommandStatus.ACK_FAILED
                    || command.getStatus() == DeviceCommandStatus.FAILED) {
                log.info("指令已经结束，忽略重复 ACK，commandId={}", commandId);
                return;
            }

            if (success) {
                command.setStatus(DeviceCommandStatus.ACK_SUCCESS);
                command.setResultMessage("设备执行成功");
            } else {
                command.setStatus(DeviceCommandStatus.ACK_FAILED);
                command.setResultMessage("设备执行失败");
            }

            redisTemplate.opsForValue().set(
                    key,
                    objectMapper.writeValueAsString(command),
                    24,
                    TimeUnit.HOURS
            );

            log.info("指令 ACK 处理完成，commandId={}, status={}",
                    commandId, command.getStatus());

        } catch (Exception e) {
            log.error("处理设备 ACK 异常，commandId={}", commandId, e);
        }
    }
}
