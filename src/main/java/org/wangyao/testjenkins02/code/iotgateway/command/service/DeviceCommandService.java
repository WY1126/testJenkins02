package org.wangyao.testjenkins02.code.iotgateway.command.service;

import org.wangyao.testjenkins02.code.iotgateway.command.entity.DeviceCommand;

/**
 *
 * @author WangYao
 * date: 2026/12/13/18:00
 * description:
 */
public interface DeviceCommandService {

    /**
     * 向设备下发指令
     */
    boolean sendCommand(DeviceCommand command);
}