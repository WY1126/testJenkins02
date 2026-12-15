package org.wangyao.testjenkins02.code.iotgateway.model;

import lombok.Data;

/**
 *
 * @author WangYao
 * date: 2026/12/15/17:10
 * description:
 */
@Data
public class DeviceModelBinding {

    private String deviceId;

    private Long productId;

    private Long thingModelId;

    private String protocolType;
}