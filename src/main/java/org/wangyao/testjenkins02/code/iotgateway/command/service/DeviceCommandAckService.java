package org.wangyao.testjenkins02.code.iotgateway.command.service;

import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;

/**
 *
 * @author WangYao
 * date: 2026/12/13/18:04
 * description:
 */
public interface DeviceCommandAckService {

    /**
     * 处理设备 ACK
     */
    void handleAck(
            DeviceSession session,
            long commandId,
            boolean success
    );
}