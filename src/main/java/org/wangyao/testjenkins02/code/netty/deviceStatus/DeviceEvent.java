package org.wangyao.testjenkins02.code.netty.deviceStatus;

/**
 *
 * @author WangYao
 * date: 2026/12/03/23:00
 * description:
 */
public enum DeviceEvent {

    TAKEOFF,          // 起飞
    LAND,             // 降落
    RETURN_HOME,      // 开始返航
    START_CHARGING,   // 开始充电
    STOP_CHARGING,    // 停止充电
    REPORT_FAULT,     // 上报故障
    FAULT_RECOVERED   // 故障恢复
}