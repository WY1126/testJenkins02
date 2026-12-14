package org.wangyao.testjenkins02.code.iotgateway.command.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.buffer.Unpooled;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.command.enums.DeviceCommandStatus;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.command.entity.DeviceCommand;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.command.service.DeviceCommandService;
import org.wangyao.testjenkins02.code.iotgateway.protocol.decode.BinaryCommandEncoder;

import java.util.List;
import java.util.Objects;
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
public class DeviceCommandServiceImpl implements DeviceCommandService {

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

        DeviceSession session = channelManager.getSession(command.getDeviceId());

        // 1. 检查设备连接
        if (session == null
                || session.getChannel() == null
                || !session.getChannel().isActive()
                || !channelManager.isCurrentSession(session)) {

            log.warn("设备不在线，无法发送指令，commandId={}",
                    command.getCommandId());

            command.setStatus(DeviceCommandStatus.FAILED);
            command.setResultMessage("设备不在线，指令发送失败");

            saveCommand(command);

            return false;
        }

        // 2. 先编码，避免编码异常后状态变成 SENT
        byte[] data;

        try {
            data = commandEncoder.encode(command);
        } catch (Exception e) {

            command.setStatus(DeviceCommandStatus.FAILED);
            command.setResultMessage("指令编码失败：" + e.getMessage());

            saveCommand(command);

            log.error("指令编码失败，commandId={}",
                    command.getCommandId(), e);

            return false;
        }

        // 3. 设置发送状态
        command.setStatus(DeviceCommandStatus.SENT);
        command.setLastSendTime(System.currentTimeMillis());

        // 当前发送轮次
        int attempt = command.getRetryCount();

        saveCommand(command);

        // 4. 发送指令
        session.getChannel().writeAndFlush(
                Unpooled.wrappedBuffer(data)
        ).addListener(future -> {

            if (future.isSuccess()) {

                log.info("指令发送完成，commandId={}, retryCount={}", command.getCommandId(), attempt);

                // 5. Netty 写成功后安排超时检查
                long sendTime = command.getLastSendTime();

                commandScheduler.schedule(
                        () -> checkTimeout(
                                command.getCommandId(),
                                attempt,
                                sendTime),
                        command.getTimeoutMillis(),
                        TimeUnit.MILLISECONDS
                );

            } else {
                log.error("指令写入失败，commandId={}", command.getCommandId(), future.cause());
                markSendFailed(command.getCommandId(), attempt, 0, future.cause());
            }
        });

        return true;
    }

    /**
     * 标记指令发送失败
     */
    /**
     * 原子更新指令发送失败状态
     *
     * 只有状态、重试次数、发送时间都匹配时，
     * 才允许将 SENT 更新为 FAILED。
     */
    private void markSendFailed(
            String commandId,
            int attempt,
            long expectedSendTime,
            Throwable cause) {

        String key = COMMAND_KEY_PREFIX + commandId;

        for (int i = 0; i < 3; i++) {

            Boolean updated = redisTemplate.execute(
                    new SessionCallback<Boolean>() {

                        @Override
                        public Boolean execute(RedisOperations operations) {

                            operations.watch(key);

                            String json = (String) operations
                                    .opsForValue().get(key);

                            if (json == null) {
                                operations.unwatch();
                                return false;
                            }

                            DeviceCommand latest;

                            try {
                                latest = objectMapper.readValue(
                                        json, DeviceCommand.class);
                            } catch (Exception e) {
                                operations.unwatch();
                                throw new IllegalStateException(
                                        "读取指令失败：" + commandId, e);
                            }

                            // 校验当前状态
                            if (latest.getStatus() != DeviceCommandStatus.SENT) {
                                operations.unwatch();
                                return false;
                            }

                            // 校验重试轮次
                            if (!Objects.equals(
                                    latest.getRetryCount(), attempt)) {
                                operations.unwatch();
                                return false;
                            }

                            // 校验发送时间
                            if (!Objects.equals(
                                    latest.getLastSendTime(), expectedSendTime)) {
                                operations.unwatch();
                                return false;
                            }

                            latest.setStatus(DeviceCommandStatus.FAILED);

                            latest.setResultMessage(
                                    "Netty 写入失败：" + cause.getMessage());

                            try {
                                String updatedJson =
                                        objectMapper.writeValueAsString(latest);

                                operations.multi();

                                operations.opsForValue().set(
                                        key,
                                        updatedJson,
                                        24,
                                        TimeUnit.HOURS
                                );

                                List<Object> result = operations.exec();

                                // Redis WATCH 冲突
                                return result != null;

                            } catch (Exception e) {
                                throw new IllegalStateException(
                                        "更新指令失败状态异常", e);
                            }
                        }
                    });

            if (Boolean.TRUE.equals(updated)) {

                log.error("指令状态已更新为 FAILED，commandId={}, retryCount={}",
                        commandId, attempt);

                return;
            }

            // false 表示状态或轮次不匹配，不应该覆盖最新状态
            if (Boolean.FALSE.equals(updated)) {
                log.info("指令状态已变化，忽略发送失败更新，commandId={}",
                        commandId);
                return;
            }

            // null 表示 WATCH 冲突，尝试重新更新
        }

        log.error("多次尝试更新发送失败状态均发生 Redis 冲突，commandId={}",
                commandId);
    }
    private void checkTimeout(
            String commandId,
            int attempt,
            Long expectedSendTime) {

        DeviceCommand command = getCommand(commandId);

        if (command == null) {
            return;
        }

        // 状态不匹配，旧任务直接退出
        if (command.getStatus() != DeviceCommandStatus.SENT) {
            return;
        }

        // 不是当前发送轮次
        if (!Objects.equals(command.getRetryCount(), attempt)
                || !Objects.equals(command.getLastSendTime(), expectedSendTime)) {
            return;
        }

        // 再次确认是否达到超时时间
        long elapsed = System.currentTimeMillis() - expectedSendTime;

        if (elapsed < command.getTimeoutMillis()) {

            long remaining = command.getTimeoutMillis() - elapsed;

            commandScheduler.schedule(
                    () -> checkTimeout(commandId, attempt, expectedSendTime),
                    remaining,
                    TimeUnit.MILLISECONDS
            );

            return;
        }

        log.warn("指令 ACK 超时，commandId={}, retryCount={}",
                commandId, attempt);

        // 原子更新 Redis 状态
        TimeoutTransition transition = claimTimeout(commandId, attempt, expectedSendTime);

        if (transition == null) {
            return;
        }

        switch (transition.getAction()) {

            case RETRY:

                DeviceCommand retryCommand = transition.getCommand();

                log.info("准备重试指令，commandId={}, retryCount={}",
                        commandId, retryCommand.getRetryCount());

                sendRetryAttempt(retryCommand);
                break;

            case TIMEOUT:

                log.error("指令最终超时，commandId={}", commandId);
                break;

            case CONFLICT:

                // 有其他线程同时修改了 Redis，稍后重新检查
                commandScheduler.schedule(
                        () -> checkTimeout(
                                commandId,
                                attempt,
                                expectedSendTime),
                        100,
                        TimeUnit.MILLISECONDS
                );
                break;

            case NOT_ELIGIBLE:

                log.info("指令状态或发送轮次已变化，忽略旧超时任务，commandId={}",
                        commandId);
                break;

            default:
                break;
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



    private enum TimeoutAction {
        RETRY,          // 允许重试
        TIMEOUT,        // 重试次数耗尽
        NOT_ELIGIBLE,   // 状态或发送轮次不匹配
        CONFLICT        // Redis 并发冲突
    }

    private static class TimeoutTransition {

        private final TimeoutAction action;

        private final DeviceCommand command;

        public TimeoutTransition(
                TimeoutAction action,
                DeviceCommand command) {
            this.action = action;
            this.command = command;
        }

        public TimeoutAction getAction() {
            return action;
        }

        public DeviceCommand getCommand() {
            return command;
        }
    }

    /**
     * 原子化检查超时并更新重试状态
     *
     * 只有当前指令仍然是 SENT，
     * 且 retryCount 和 lastSendTime 都匹配时，
     * 才允许执行重试。
     */
    private TimeoutTransition claimTimeout(
            String commandId,
            int expectedAttempt,
            Long expectedSendTime) {

        String key = COMMAND_KEY_PREFIX + commandId;

        return redisTemplate.execute(
                new SessionCallback<TimeoutTransition>() {

                    @Override
                    public TimeoutTransition execute(
                            RedisOperations operations) {

                        // 1. 监视当前指令
                        operations.watch(key);

                        // 2. 读取最新状态
                        String json = (String) operations.opsForValue().get(key);

                        if (json == null) {
                            operations.unwatch();

                            return new TimeoutTransition(
                                    TimeoutAction.NOT_ELIGIBLE, null);
                        }

                        DeviceCommand command;

                        try {
                            command = objectMapper.readValue(
                                    json, DeviceCommand.class);
                        } catch (Exception e) {
                            operations.unwatch();
                            throw new IllegalStateException(
                                    "读取指令失败：" + commandId, e);
                        }

                        // 3. 校验当前状态
                        if (command.getStatus() != DeviceCommandStatus.SENT) {
                            operations.unwatch();

                            return new TimeoutTransition(
                                    TimeoutAction.NOT_ELIGIBLE, null);
                        }

                        // 4. 校验发送轮次
                        if (!Objects.equals(
                                command.getRetryCount(), expectedAttempt)
                                || !Objects.equals(
                                command.getLastSendTime(), expectedSendTime)) {

                            operations.unwatch();

                            return new TimeoutTransition(
                                    TimeoutAction.NOT_ELIGIBLE, null);
                        }

                        // 5. 判断是否还有重试机会
                        if (command.getRetryCount()
                                < command.getMaxRetryCount()) {

                            command.setRetryCount(
                                    command.getRetryCount() + 1);

                            command.setLastSendTime(
                                    System.currentTimeMillis());

                            command.setResultMessage(null);

                            TimeoutAction action = TimeoutAction.RETRY;

                            return saveTimeoutTransition(
                                    operations, key, command, action);
                        }

                        // 6. 达到最大重试次数，进入 TIMEOUT
                        command.setStatus(DeviceCommandStatus.TIMEOUT);

                        command.setResultMessage(
                                "超过最大重试次数，未收到设备 ACK");

                        return saveTimeoutTransition(
                                operations,
                                key,
                                command,
                                TimeoutAction.TIMEOUT);
                    }
                });
    }

    /**
     * 提交 Redis 事务
     */
    private TimeoutTransition saveTimeoutTransition(
            RedisOperations operations,
            String key,
            DeviceCommand command,
            TimeoutAction action) {

        try {
            String updatedJson =
                    objectMapper.writeValueAsString(command);

            operations.multi();

            operations.opsForValue().set(
                    key,
                    updatedJson,
                    24,
                    TimeUnit.HOURS
            );

            List<Object> result = operations.exec();

            // WATCH 冲突，说明其他线程修改了 Key
            if (result == null) {
                return new TimeoutTransition(
                        TimeoutAction.CONFLICT, null);
            }

            return new TimeoutTransition(action, command);

        } catch (Exception e) {
            operations.discard();
            throw new IllegalStateException(
                    "更新指令超时状态失败", e);
        }
    }


    /**
     * 发送已经完成状态更新的重试指令
     */
    private void sendRetryAttempt(DeviceCommand command) {

        DeviceSession session = channelManager.getSession(command.getDeviceId());

        int attempt = command.getRetryCount();
        long sendTime = command.getLastSendTime();

        // 检查设备连接
        if (session == null
                || session.getChannel() == null
                || !session.getChannel().isActive()
                || !channelManager.isCurrentSession(session)) {

            markSendFailed(
                    command.getCommandId(),
                    attempt,
                    sendTime,
                    new IllegalStateException("设备不在线"));

            return;
        }

        try {
            byte[] data = commandEncoder.encode(command);

            // 发送前再检查一次当前轮次是否仍然有效
            DeviceCommand latest = getCommand(command.getCommandId());

            if (latest == null
                    || latest.getStatus() != DeviceCommandStatus.SENT
                    || !Objects.equals(latest.getRetryCount(), attempt)
                    || !Objects.equals(latest.getLastSendTime(), sendTime)) {
                return;
            }

            session.getChannel().writeAndFlush(Unpooled.wrappedBuffer(data)).addListener(future -> {

                if (future.isSuccess()) {
                    log.info("指令重试发送完成，commandId={}, retryCount={}", command.getCommandId(), attempt);

                    commandScheduler.schedule(
                            () -> checkTimeout(
                                    command.getCommandId(),
                                    attempt,
                                    sendTime),
                            command.getTimeoutMillis(),
                            TimeUnit.MILLISECONDS);

                } else {

                    log.error("指令重试写入失败，commandId={}", command.getCommandId(), future.cause());

                    markSendFailed(
                            command.getCommandId(),
                            attempt,
                            sendTime,
                            future.cause()
                    );
                }
            });

        } catch (Exception e) {
            markSendFailed(command.getCommandId(), attempt, sendTime, e);

            log.error("指令重试异常，commandId={}", command.getCommandId(), e);
        }
    }
}

