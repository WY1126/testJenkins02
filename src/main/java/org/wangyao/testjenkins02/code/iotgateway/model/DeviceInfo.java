package org.wangyao.testjenkins02.code.iotgateway.model;

/**
 *
 * @author WangYao
 * date: 2026/12/10/16:51
 * description:
 */

import lombok.Data;

import java.io.Serializable;

/**
 * 设备注册信息
 *
 * 用于设备认证成功后返回设备基础信息。
 */
@Data
public class DeviceInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 设备唯一标识
     */
    private String deviceId;

    /**
     * 设备名称
     */
    private String deviceName;

    /**
     * 设备所属厂商
     */
    private String manufacturer;

    /**
     * 设备协议类型
     *
     * 例如：
     * UAV_JSON_A
     * UAV_JSON_C
     * UAV_BINARY_B
     */
    private String protocolType;

    /**
     * 设备状态：0 禁用，1 启用
     */
    private Integer status;
}