package org.wangyao.testjenkins02.code.iotgateway.thingmodel.dto;

import lombok.Data;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModel;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelEvent;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProperty;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelServiceEntity;

import java.util.ArrayList;
import java.util.List;

/** 物模型完整定义：主表 + 属性 + 事件 + 服务 */
@Data
public class ThingModelDetail {

    private ThingModel model;

    private List<ThingModelProperty> properties = new ArrayList<>();

    private List<ThingModelEvent> events = new ArrayList<>();

    private List<ThingModelServiceEntity> services = new ArrayList<>();
}
