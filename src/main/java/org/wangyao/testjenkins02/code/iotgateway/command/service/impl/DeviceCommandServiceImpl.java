package org.wangyao.testjenkins02.code.iotgateway.command.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.buffer.Unpooled;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.command.enums.DeviceCommandStatus;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.command.entity.DeviceCommand;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.command.service.DeviceCommandService;
import org.wangyao.testjenkins02.code.iotgateway.protocol.decode.BinaryCommandEncoder;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 *
 * @author WangYao
 * date: 2026/12/13/18:01
 * description:
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceCommandServiceImpl
        implements DeviceCommandService {

    private final DeviceChannelManager channelManager;

    private final BinaryCommandEncoder commandEncoder;
    private final ScheduledExecutorService commandScheduler;

    private static final String COMMAND_KEY_PREFIX = "iot:command:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private void saveCommand(DeviceCommand command) {
        try {
            String key = COMMAND_KEY_PREFIX + command.getCommandId();

            String json = objectMapper.writeValueAsString(command);

            redisTemplate.opsForValue().set(
                    key,
                    json,
                    24,
                    TimeUnit.HOURS
            );

        } catch (JsonProcessingException e) {
            throw new RuntimeException("保存设备指令失败", e);
        }
    }

    @Override
    public boolean sendCommand(DeviceCommand command) {

        command.setStatus(DeviceCommandStatus.PENDING);
        command.setRetryCount(0);
        command.setMaxRetryCount(3);
        command.setTimeoutMillis(10000L);

        saveCommand(command);

        return sendAttempt(command);
    }
    private boolean sendAttempt(DeviceCommand command) {

        DeviceSession session =
                channelManager.getSession(command.getDeviceId());

        if (session == null
                || session.getChannel() == null
                || !session.getChannel().isActive()
                || !channelManager.isCurrentSession(session)) {
            log.warn("设备不在线，commandId={}", command.getCommandId());
            return false;
        }

        command.setStatus(DeviceCommandStatus.SENT);
        command.setLastSendTime(System.currentTimeMillis());

        // 先保存发送状态
        saveCommand(command);

        byte[] data = commandEncoder.encode(command);

        int attempt = command.getRetryCount();

        session.getChannel().writeAndFlush(
                Unpooled.wrappedBuffer(data)
        ).addListener(future -> {

            if (future.isSuccess()) {
                log.info("指令发送完成，commandId={}, retryCount={}",
                        command.getCommandId(), attempt);
            } else {
                log.error("指令写入失败，commandId={}",
                        command.getCommandId(), future.cause());
            }
        });

        // 发送后安排 ACK 超时检查
        commandScheduler.schedule(
                () -> checkTimeout(command.getCommandId(), attempt),
                command.getTimeoutMillis(),
                TimeUnit.MILLISECONDS
        );

        return true;
    }

    private void checkTimeout(String commandId, int attempt) {

        DeviceCommand command = getCommand(commandId);

        if (command == null) {
            return;
        }

        // 已经收到 ACK，不再处理
        if (command.getStatus() != DeviceCommandStatus.SENT) {
            return;
        }

        // 防止旧的定时任务影响后续重试
        if (command.getRetryCount() != attempt) {
            return;
        }

        // 检查是否真的超时
        long elapsed = System.currentTimeMillis()
                - command.getLastSendTime();

        if (elapsed < command.getTimeoutMillis()) {
            return;
        }

        log.warn("指令 ACK 超时，commandId={}, retryCount={}",
                commandId, attempt);

        if (command.getRetryCount() < command.getMaxRetryCount()) {

            command.setRetryCount(command.getRetryCount() + 1);

            log.info("准备重试指令，commandId={}, retryCount={}",
                    commandId, command.getRetryCount());

            sendAttempt(command);

        } else {

            command.setStatus(DeviceCommandStatus.FAILED);
            command.setResultMessage("超过最大重试次数，设备未确认");

            saveCommand(command);

            log.error("指令最终失败，commandId={}", commandId);
        }
    }

    private DeviceCommand getCommand(String commandId) {
        try {
            String json = redisTemplate.opsForValue()
                    .get("iot:command:" + commandId);

            if (json == null) {
                return null;
            }

            return objectMapper.readValue(json, DeviceCommand.class);

        } catch (Exception e) {
            log.error("读取指令状态失败", e);
            return null;
        }
    }

//    @Override
    public boolean sendCommand2(DeviceCommand command) {

        DeviceSession session =
                channelManager.getSession(command.getDeviceId());

        if (session == null
                || session.getChannel() == null
                || !session.getChannel().isActive()) {
            log.warn("设备不在线：{}", command.getDeviceId());
            return false;
        }

        if (!channelManager.isCurrentSession(session)) {
            log.warn("设备连接已失效：{}", command.getDeviceId());
            return false;
        }

        byte[] data = commandEncoder.encode(command);

        session.getChannel().writeAndFlush(
                Unpooled.wrappedBuffer(data)
        ).addListener(future -> {
            if (future.isSuccess()) {
                log.info("二进制指令发送成功，commandId={}",
                        command.getCommandId());
            } else {
                log.error("二进制指令发送失败",
                        future.cause());
            }
        });

        return true;
    }
}