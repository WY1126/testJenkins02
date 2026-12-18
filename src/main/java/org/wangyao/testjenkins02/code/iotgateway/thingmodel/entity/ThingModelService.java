package org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity;

import lombok.Data;

/**
 *
 * @author WangYao
 * date: 2026/12/18/16:20
 * description: 物模型 服务
 */
@Data
public class ThingModelService {

    private Long id;

    private Long modelId;

    private String serviceIdentifier;

    private String serviceName;

    private String description;

    private Integer callType;

    private Integer enabled;
}
