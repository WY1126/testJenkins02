package org.wangyao.testjenkins02.code.netty.deviceStatus;

/**
 *
 * @author WangYao
 * date: 2026/12/03/23:00
 * description:
 */
public enum DeviceRunStatus {

    UNKNOWN,       // 未知
    IDLE,          // 待机
    FLYING,        // 飞行中
    RETURNING,     // 返航中
    CHARGING,      // 充电中
    FAULT          // 故障
}