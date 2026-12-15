package org.wangyao.testjenkins02.code.iotgateway.thingmodel.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.dto.ThingModelDetail;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.Product;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModel;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.service.ThingModelService;

import java.util.List;
import java.util.Map;

/** 物模型查询接口：用于验证数据库连通性与查询链路 */
@RestController
@RequestMapping("/api/thingmodel")
@RequiredArgsConstructor
public class ThingModelController {

    private final ThingModelService thingModelService;

    /** 数据库连通性检查 */
    @GetMapping("/db-info")
    public Map<String, Object> dbInfo() {
        return thingModelService.databaseInfo();
    }

    /** 产品列表 */
    @GetMapping("/products")
    public List<Product> listProducts() {
        return thingModelService.listProducts();
    }

    /** 按 ID 查询产品 */
    @GetMapping("/products/{id}")
    public Product getProduct(@PathVariable Long id) {
        return thingModelService.getProduct(id);
    }

    /** 按 productKey 查询产品 */
    @GetMapping("/products/key/{productKey}")
    public Product getProductByKey(@PathVariable String productKey) {
        return thingModelService.getProductByKey(productKey);
    }

    /** 物模型列表，可按 productId 过滤 */
    @GetMapping("/models")
    public List<ThingModel> listModels(
            @RequestParam(required = false) Long productId) {
        return thingModelService.listModels(productId);
    }

    /** 按 ID 查询物模型主表 */
    @GetMapping("/models/{modelId}")
    public ThingModel getModel(@PathVariable Long modelId) {
        return thingModelService.getModel(modelId);
    }

    /** 物模型完整定义：主表 + 属性 + 事件 + 服务 */
    @GetMapping("/models/{modelId}/detail")
    public ThingModelDetail getModelDetail(@PathVariable Long modelId) {
        return thingModelService.getModelDetail(modelId);
    }
}
