package org.wangyao.testjenkins02.code.iotgateway.model;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * 设备最新状态
 */
@Data
public class DeviceStatus implements Serializable {

    /**
     * 设备编号
     */
    private String deviceId;

    /**
     * 电量
     */
    private Integer battery;

    /**
     * 高度
     */
    private Double altitude;

    /**
     * 在线状态
     */
    private Boolean online;

    /**
     * 设备上报时间
     */
    private Long reportTime;

    /**
     * 服务端接收时间
     */
    private Long receiveTime;

    /**
     * 协议类型
     */
    private String protocolType;


    private long updateTime;

    private Map<String, Object> properties;

}