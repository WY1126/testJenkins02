package org.wangyao.testjenkins02.code.iotgateway.service;

import org.springframework.stereotype.Service;

/**
 *
 * @author WangYao
 * date: 2026/12/09/15:56
 * description:
 */

import org.wangyao.testjenkins02.code.iotgateway.model.DeviceInfo;

public interface DeviceAuthService {

    /**
     * 设备统一认证
     *
     * @param deviceId 设备编号
     * @param token    设备认证凭证
     * @return 认证成功返回设备信息，失败返回 null
     */
    DeviceInfo authenticate(String deviceId, String token);
}