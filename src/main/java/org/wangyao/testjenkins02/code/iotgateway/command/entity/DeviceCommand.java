package org.wangyao.testjenkins02.code.iotgateway.command.entity;

import lombok.Builder;
import lombok.Data;
import org.wangyao.testjenkins02.code.iotgateway.command.enums.DeviceCommandStatus;

import java.util.Map;

/**
 *
 * @author WangYao
 * date: 2026/12/13/18:00
 * description: 设备指令
 */
@Data
@Builder
public class DeviceCommand {

    /**
     * 指令唯一ID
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
    private DeviceCommandStatus status;

    /**
     * 已重试次数
     */
    private Integer retryCount;

    /**
     * 最大重试次数
     */
    private Integer maxRetryCount;

    /**
     * 最后发送时间
     */
    private Long lastSendTime;

    /**
     * ACK 超时时间
     */
    private Long timeoutMillis;

    /**
     * 设备执行结果
     */
    private String resultMessage;

}