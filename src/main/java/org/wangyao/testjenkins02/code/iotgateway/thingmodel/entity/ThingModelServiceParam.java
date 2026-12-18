package org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity;

import lombok.Data;

/**
 *
 * @author WangYao
 * date: 2026/12/18/16:20
 * description:  服务请求参数
 */
@Data
public class ThingModelServiceParam {

    private Long id;

    private Long serviceId;

    private String paramIdentifier;

    private String paramName;

    private String dataType;

    private Integer paramDirection;

    private Boolean required;

    private String description;
}