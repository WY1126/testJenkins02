package org.wangyao.testjenkins02.code.netty.deviceStatus;

import org.springframework.stereotype.Component;

/**
 *
 * @author WangYao
 * date: 2026/12/03/22:59
 * description: 设备状态转换
 */
@Component
public class DeviceStateMachine {

    public DeviceRunStatus transition(
            DeviceRunStatus current,
            DeviceEvent event) {

        switch (current) {

            case IDLE:
                if (event == DeviceEvent.TAKEOFF) {
                    return DeviceRunStatus.FLYING;
                }
                if (event == DeviceEvent.START_CHARGING) {
                    return DeviceRunStatus.CHARGING;
                }
                if (event == DeviceEvent.REPORT_FAULT) {
                    return DeviceRunStatus.FAULT;
                }
                break;

            case FLYING:
                if (event == DeviceEvent.RETURN_HOME) {
                    return DeviceRunStatus.RETURNING;
                }
                if (event == DeviceEvent.LAND) {
                    return DeviceRunStatus.IDLE;
                }
                if (event == DeviceEvent.REPORT_FAULT) {
                    return DeviceRunStatus.FAULT;
                }
                break;

            case RETURNING:
                if (event == DeviceEvent.LAND) {
                    return DeviceRunStatus.IDLE;
                }
                if (event == DeviceEvent.REPORT_FAULT) {
                    return DeviceRunStatus.FAULT;
                }
                break;

            case CHARGING:
                if (event == DeviceEvent.STOP_CHARGING) {
                    return DeviceRunStatus.IDLE;
                }
                if (event == DeviceEvent.REPORT_FAULT) {
                    return DeviceRunStatus.FAULT;
                }
                break;

            case FAULT:
                if (event == DeviceEvent.FAULT_RECOVERED) {
                    return DeviceRunStatus.IDLE;
                }
                break;

            default:
                break;
        }

        throw new IllegalStateException(
                "非法状态转换，current=" + current
                        + ", event=" + event
        );
    }
}