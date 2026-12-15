package org.wangyao.testjenkins02.code.iotgateway.thingmodel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceModelBinding;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.Device;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.Product;

/**
 *
 * @author WangYao
 * date: 2026/12/15/17:28
 * description:
 */
public interface DeviceMapper extends BaseMapper<Device> {

    DeviceModelBinding getBinding();
}
