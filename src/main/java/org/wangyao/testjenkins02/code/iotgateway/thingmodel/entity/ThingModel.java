package org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 物模型主表
 */
@Data
@TableName("iot_thing_model")
public class ThingModel implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属产品ID
     */
    private Long productId;

    /**
     * 模型名称
     */
    private String modelName;

    /**
     * 模型版本
     */
    private Integer modelVersion;

    /**
     * DRAFT / PUBLISHED / DISABLED
     */
    private String status;

    private String description;

    private LocalDateTime publishTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}