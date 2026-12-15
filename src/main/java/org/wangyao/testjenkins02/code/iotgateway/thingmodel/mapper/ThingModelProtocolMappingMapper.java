package org.wangyao.testjenkins02.code.iotgateway.thingmodel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProtocolMapping;

import java.util.List;

@Mapper
public interface ThingModelProtocolMappingMapper extends BaseMapper<ThingModelProtocolMapping> {

    List<ThingModelProtocolMapping> selectByModelAndMessage(
            Long thingModelId,
            String direction,
            Integer messageType);
}