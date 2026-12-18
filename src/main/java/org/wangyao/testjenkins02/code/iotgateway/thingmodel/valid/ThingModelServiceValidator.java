package org.wangyao.testjenkins02.code.iotgateway.thingmodel.valid;

import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity.ThingModelServiceParam;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 *
 * @author WangYao
 * date: 2026/12/18/16:57
 * description:
 */
@Component
public class ThingModelServiceValidator {

    /**
     * 校验物模型服务输入参数
     */
    public void validate(
            List<ThingModelServiceParam> definitions,
            Map<String, Object> params) {

        if (definitions == null || definitions.isEmpty()) {
            if (params != null && !params.isEmpty()) {
                throw new IllegalArgumentException("该服务没有定义输入参数");
            }
            return;
        }

        Map<String, Object> actualParams =
                params == null ? Collections.emptyMap() : params;

        for (ThingModelServiceParam definition : definitions) {

            // 只校验输入参数
            if (definition.getParamDirection() == null
                    || definition.getParamDirection() != 0) {
                continue;
            }

            String identifier = definition.getParamIdentifier();

            Object value = actualParams.get(identifier);

            // 1. 必填校验
            if (Boolean.TRUE.equals(definition.getRequired())
                    && value == null) {

                throw new IllegalArgumentException(
                        "缺少必填参数：" + identifier
                );
            }

            // 2. 非必填参数没有传入，跳过类型校验
            if (value == null) {
                continue;
            }

            // 3. 类型校验
            validateType(identifier, definition.getDataType(), value);
        }

        // 4. 检查是否存在未定义的参数
        Set<String> allowedParams = definitions.stream()
                .filter(item -> Integer.valueOf(0)
                        .equals(item.getParamDirection()))
                .map(ThingModelServiceParam::getParamIdentifier)
                .collect(Collectors.toSet());

        for (String key : actualParams.keySet()) {
            if (!allowedParams.contains(key)) {
                throw new IllegalArgumentException(
                        "存在未定义的服务参数：" + key
                );
            }
        }
    }

    private void validateType(
            String identifier,
            String dataType,
            Object value) {

        boolean valid;

        switch (dataType.toUpperCase()) {

            case "INTEGER":
                valid = value instanceof Integer
                        || value instanceof Short
                        || value instanceof Byte;
                break;

            case "FLOAT":
                valid = value instanceof Number;
                break;

            case "BOOLEAN":
                valid = value instanceof Boolean;
                break;

            case "STRING":
                valid = value instanceof String;
                break;

            default:
                throw new IllegalArgumentException(
                        "不支持的数据类型：" + dataType
                );
        }

        if (!valid) {
            throw new IllegalArgumentException(
                    "参数类型错误：" + identifier
                            + "，期望类型：" + dataType
                            + "，实际类型：" + value.getClass().getSimpleName()
            );
        }
    }
}