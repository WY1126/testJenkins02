package org.wangyao.testjenkins02.code.iotgateway.event.entity;

import lombok.Data;

import java.util.Map;

/**
 *
 * @author WangYao
 * date: 2026/12/16/16:09
 * description: 事件
 */
@Data
public class DeviceEventMessage {

    /** 设备编号 */
    private String deviceId;

    /** 事件唯一编号 */
    private Long eventId;

    /** 事件编码 */
    private Integer eventCode;

    /** 事件标识 */
    private String eventIdentifier;

    /** 事件级别：1信息、2警告、3严重 */
    private Integer level;

    /** Unix 时间戳，秒 */
    private Long eventTime;

    /** 事件参数 */
    private Map<String, Object> eventData;
}