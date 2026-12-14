package org.wangyao.testjenkins02.code.iotgateway.shadow.service;

/**
 *
 * @author WangYao
 * date: 2026/12/14/16:34
 * description:
 */

/**
 * 设备影子同步服务
 */
public interface DeviceShadowSyncService {

    /**
     * 设备上线后同步期望配置
     *
     * @param deviceId 设备ID
     */
    void syncDevice(String deviceId);
}