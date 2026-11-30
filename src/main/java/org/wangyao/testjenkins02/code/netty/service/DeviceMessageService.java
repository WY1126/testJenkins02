package org.wangyao.testjenkins02.code.netty.service;

import org.wangyao.testjenkins02.code.mqtt.DeviceMessage1;

/**
 *
 * @author WangYao
 * date: 2026/11/29/10:09
 * description:
 */

public interface DeviceMessageService {

    /**
     * 处理统一设备消息
     */
    void handle(DeviceMessage1 message);
}
