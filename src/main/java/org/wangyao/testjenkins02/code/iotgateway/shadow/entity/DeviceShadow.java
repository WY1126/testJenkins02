package org.wangyao.testjenkins02.code.iotgateway.shadow.entity;

import lombok.Data;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 *
 * @author WangYao
 * date: 2026/12/13/17:30
 * description: 设备影子
 */
@Data
public class DeviceShadow implements Serializable {

    /**
     * 设备ID
     */
    private String deviceId;

    /**
     * 平台期望状态
     */
    private Map<String, Object> desired = new HashMap<>();

    /**
     * 设备实际状态
     */
    private Map<String, Object> reported = new HashMap<>();

    /**
     * 整个影子文档版本
     */
    private Long version = 0L;

    /**
     * Desired 配置版本
     */
    private Long desiredVersion = 0L;

    /**
     * 更新时间
     */
    private Long updateTime;

    /**
     * 设备已经应用的期望配置版本
     */
    private Long reportedVersion = 0L;

}