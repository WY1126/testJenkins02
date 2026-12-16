package org.wangyao.testjenkins02.code.iotgateway.event.entity;

import lombok.Data;

/**
 *
 * @author WangYao
 * date: 2026/12/16/17:20
 * description:
 */
@Data
public class DeviceEventRecord {

    private String deviceId;

    private Long eventId;

    private Integer eventCode;

    private String eventIdentifier;

    private Integer eventLevel;

    private Long eventTime;

    /**
     * JSON 字符串
     */
    private String eventDataJson;
}