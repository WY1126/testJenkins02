package org.wangyao.testjenkins02.code.iotgateway.model;

import lombok.Data;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:46
 * description:
 */
@Data
public class DeviceTelemetry {

    /**
     * 电池电量
     */
    private Integer battery;

    /**
     * 飞行高度，单位米
     */
    private Double altitude;

    /**
     * 设备上报时间
     */
    private Long reportTime;

    /**
     * 服务端接收时间
     */
    private Long receiveTime;

    /**
     * 设备ID
     */
    private String deviceId;

    /**
     * 协议类型
     */
    private String protocolType;
}