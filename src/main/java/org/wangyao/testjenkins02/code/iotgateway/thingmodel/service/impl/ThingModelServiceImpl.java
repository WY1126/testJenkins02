package org.wangyao.testjenkins02.code.iotgateway.thingmodel.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.dto.ThingModelDetail;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.Product;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModel;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelEvent;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelProperty;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelServiceEntity;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.mapper.ProductMapper;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.mapper.ThingModelEventMapper;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.mapper.ThingModelMapper;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.mapper.ThingModelPropertyMapper;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.mapper.ThingModelServiceMapper;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.service.ThingModelService;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ThingModelServiceImpl implements ThingModelService {

    private final DataSource dataSource;
    private final ProductMapper productMapper;
    private final ThingModelMapper thingModelMapper;
    private final ThingModelPropertyMapper propertyMapper;
    private final ThingModelEventMapper eventMapper;
    private final ThingModelServiceMapper serviceMapper;

    @Override
    public Map<String, Object> databaseInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData meta = connection.getMetaData();
            info.put("connected", true);
            info.put("databaseProduct", meta.getDatabaseProductName());
            info.put("databaseVersion", meta.getDatabaseProductVersion());
            info.put("url", meta.getURL());
            info.put("username", meta.getUserName());
            info.put("productTableRows", productMapper.selectCount(null));
        } catch (Exception e) {
            log.error("数据库连通性检查失败", e);
            info.put("connected", false);
            info.put("error", e.getMessage());
        }
        return info;
    }

    @Override
    public List<Product> listProducts() {
        return productMapper.selectList(
                new LambdaQueryWrapper<Product>().orderByAsc(Product::getId));
    }

    @Override
    public Product getProduct(Long id) {
        return productMapper.selectById(id);
    }

    @Override
    public Product getProductByKey(String productKey) {
        return productMapper.selectOne(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getProductKey, productKey)
                        .last("LIMIT 1"));
    }

    @Override
    public List<ThingModel> listModels(Long productId) {
        LambdaQueryWrapper<ThingModel> query = new LambdaQueryWrapper<>();
        if (productId != null) {
            query.eq(ThingModel::getProductId, productId);
        }
        return thingModelMapper.selectList(query.orderByDesc(ThingModel::getModelVersion));
    }

    @Override
    public ThingModel getModel(Long modelId) {
        return thingModelMapper.selectById(modelId);
    }

    @Override
    public ThingModelDetail getModelDetail(Long modelId) {
        ThingModelDetail detail = new ThingModelDetail();
        detail.setModel(thingModelMapper.selectById(modelId));

        detail.setProperties(propertyMapper.selectList(
                new LambdaQueryWrapper<ThingModelProperty>()
                        .eq(ThingModelProperty::getThingModelId, modelId)
                        .orderByAsc(ThingModelProperty::getSortNo)));

        detail.setEvents(eventMapper.selectList(
                new LambdaQueryWrapper<ThingModelEvent>()
                        .eq(ThingModelEvent::getThingModelId, modelId)
                        .orderByAsc(ThingModelEvent::getSortNo)));

        detail.setServices(serviceMapper.selectList(
                new LambdaQueryWrapper<ThingModelServiceEntity>()
                        .eq(ThingModelServiceEntity::getThingModelId, modelId)
                        .orderByAsc(ThingModelServiceEntity::getSortNo)));

        return detail;
    }
}
