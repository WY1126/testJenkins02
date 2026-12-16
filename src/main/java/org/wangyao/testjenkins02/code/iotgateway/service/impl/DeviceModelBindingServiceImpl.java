package org.wangyao.testjenkins02.code.iotgateway.service.impl;

import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceModelBinding;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceModelBindingService;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.mapper.DeviceMapper;

import javax.annotation.Resource;

/**
 *
 * @author WangYao
 * date: 2026/12/15/17:25
 * description:
 */
@Service
public class DeviceModelBindingServiceImpl implements DeviceModelBindingService {

    @Resource
    private DeviceMapper deviceMapper;

    @Override
    public DeviceModelBinding getBinding(String deviceId) {
        return deviceMapper.getBinding(deviceId);
    }
}
