package org.wangyao.testjenkins02.code.iotgateway.config;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProtocolMapping;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.mapper.ThingModelProtocolMappingMapper;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 *
 * @author WangYao
 * date: 2026/12/15/17:15
 * description:
 */
@Component
@RequiredArgsConstructor
public class ThingModelMappingCache {

    private final ThingModelProtocolMappingMapper mappingMapper;

    private final Cache<String, List<ThingModelProtocolMapping>> cache =
            CacheBuilder.newBuilder()
                    .maximumSize(1000)
                    .expireAfterWrite(10, TimeUnit.MINUTES)
                    .build();

    public List<ThingModelProtocolMapping> getMappings(
            Long thingModelId,
            String direction,
            Integer messageType) {

        String key = thingModelId + ":" + direction + ":" + messageType;

        try {
            return cache.get(key, () ->
                    mappingMapper.selectByModelAndMessage(
                            thingModelId,
                            direction,
                            messageType
                    )
            );
        } catch (ExecutionException e) {
            throw new IllegalStateException("加载物模型协议映射失败", e);
        }
    }

    /**
     * 物模型发布新版本或映射发生变更时调用。
     */
    public void evictModel(Long thingModelId) {
        cache.invalidateAll(
                cache.asMap().keySet().stream()
                        .filter(key -> key.startsWith(thingModelId + ":"))
                        .collect(Collectors.toList())
        );
    }
}
