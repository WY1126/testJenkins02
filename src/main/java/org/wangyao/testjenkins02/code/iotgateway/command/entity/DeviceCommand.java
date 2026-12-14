package org.wangyao.testjenkins02.code.iotgateway.command.entity;

import lombok.Builder;
import lombok.Data;
import org.wangyao.testjenkins02.code.iotgateway.command.enums.DeviceCommandStatus;

import java.util.Map;

/**
 * 设备指令
 */
@Data
@Builder
public class DeviceCommand {

    /**
     * 指令唯一ID
     * 对应二进制协议中的 4 字节无符号整数
     */
    private String commandId;

    /**
     * 设备ID
     */
    private String deviceId;

    /**
     * 指令类型
     */
    private String commandType;

    /**
     * 影子版本号
     */
    private Long shadowVersion;

    /**
     * 指令参数
     */
    private Map<String, Object> params;

    /**
     * 创建时间
     */
    private Long createTime;

    /**
     * 指令状态
     */
    @Builder.Default
    private DeviceCommandStatus status = DeviceCommandStatus.PENDING;

    /**
     * 已重试次数
     * 首次发送不计入重试次数
     */
    @Builder.Default
    private Integer retryCount = 0;

    /**
     * 最大重试次数
     */
    @Builder.Default
    private Integer maxRetryCount = 3;

    /**
     * 最后发送时间
     */
    private Long lastSendTime;

    /**
     * ACK 超时时间，单位毫秒
     */
    @Builder.Default
    private Long timeoutMillis = 10_000L;

    /**
     * 设备执行结果
     */
    private String resultMessage;
}