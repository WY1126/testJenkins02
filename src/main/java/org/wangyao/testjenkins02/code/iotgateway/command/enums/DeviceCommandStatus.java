package org.wangyao.testjenkins02.code.iotgateway.command.enums;

/**
 *
 * @author WangYao
 * date: 2026/12/13/20:03
 * description:
 */

public enum DeviceCommandStatus {

    /**
     * 等待发送
     */
    PENDING,

    /**
     * 已发送，等待 ACK
     */
    SENT,

    /**
     * 设备执行成功
     */
    ACK_SUCCESS,

    /**
     * 设备明确返回执行失败
     */
    ACK_FAILED,

    /**
     * 等待 ACK 超时，重试次数已耗尽
     */
    TIMEOUT,

    /**
     * 发送过程中发生不可恢复的错误
     */
    FAILED
}
