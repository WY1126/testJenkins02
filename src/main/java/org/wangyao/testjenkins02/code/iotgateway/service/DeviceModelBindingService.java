package org.wangyao.testjenkins02.code.iotgateway.service;

import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceModelBinding;

/**
 *
 * @author WangYao
 * date: 2026/12/15/17:10
 * description:
 */
public interface DeviceModelBindingService {

    DeviceModelBinding getBinding(String deviceId);
}