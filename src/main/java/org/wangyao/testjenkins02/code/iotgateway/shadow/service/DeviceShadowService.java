package org.wangyao.testjenkins02.code.iotgateway.shadow.service;

import org.wangyao.testjenkins02.code.iotgateway.shadow.entity.DeviceShadow;

import java.util.Map;

/**
 *
 * @author WangYao
 * date: 2026/12/13/17:31
 * description:
 */
public interface DeviceShadowService {

    /**
     * 获取设备影子
     */
    DeviceShadow getShadow(String deviceId);

    /**
     * 更新平台期望状态
     */
    DeviceShadow updateDesired(
            String deviceId,
            Map<String, Object> desired);

    /**
     * 更新设备实际上报状态
     */
    DeviceShadow updateReported(
            String deviceId,
            Map<String, Object> reported);

    /**
     * 计算期望状态与实际状态的差异
     */
    Map<String, Object> calculateDelta(DeviceShadow shadow);
}