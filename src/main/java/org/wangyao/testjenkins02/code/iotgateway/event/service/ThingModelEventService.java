package org.wangyao.testjenkins02.code.iotgateway.event.service;

import org.wangyao.testjenkins02.code.iotgateway.event.entity.DeviceEventMessage;

public interface ThingModelEventService {

    /**
     * 处理物模型事件
     *
     * @return true：首次保存成功或重复事件已存在
     */
    boolean handleEvent(DeviceEventMessage event);
}