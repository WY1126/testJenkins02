package org.wangyao.testjenkins02.code.iotgateway.thingmodel.service;

import org.wangyao.testjenkins02.code.iotgateway.thingmodel.dto.ThingModelDetail;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.Product;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModel;

import java.util.List;
import java.util.Map;

/** 物模型查询服务 */
public interface ThingModelService {

    /** 数据库连通性与元信息，用于验证数据源是否生效 */
    Map<String, Object> databaseInfo();

    List<Product> listProducts();

    Product getProduct(Long id);

    Product getProductByKey(String productKey);

    List<ThingModel> listModels(Long productId);

    ThingModel getModel(Long modelId);

    ThingModelDetail getModelDetail(Long modelId);
}
