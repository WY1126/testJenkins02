package org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 物模型事件定义
 */
@Data
@TableName("iot_thing_model_event")
public class ThingModelEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long thingModelId;

    /**
     * 事件标识
     */
    private String identifier;

    /**
     * 事件名称
     */
    private String eventName;

    /**
     * INFO / WARNING / ERROR
     */
    private String eventType;

    /**
     * 事件参数定义，JSON字符串
     */
    private String payloadSchema;

    private String description;

    private Integer sortNo;

    private LocalDateTime createTime;
}