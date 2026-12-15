package org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 物模型服务定义
 */
@Data
@TableName("iot_thing_model_service")
public class ThingModelServiceEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long thingModelId;

    /**
     * 服务标识
     */
    private String identifier;

    /**
     * 服务名称
     */
    private String serviceName;

    /**
     * SYNC / ASYNC
     */
    private String callType;

    /**
     * 输入参数定义，JSON字符串
     */
    private String inputSchema;

    /**
     * 输出参数定义，JSON字符串
     */
    private String outputSchema;

    /**
     * 是否支持幂等
     */
    private Boolean idempotent;

    /**
     * 超时时间
     */
    private Integer timeoutMs;

    private String description;

    private Integer sortNo;

    private LocalDateTime createTime;
}