package org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 物模型属性定义
 */
@Data
@TableName("iot_thing_model_property")
public class ThingModelProperty implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 物模型ID
     */
    private Long thingModelId;

    /**
     * 属性唯一标识
     */
    private String identifier;

    /**
     * 属性名称
     */
    private String propertyName;

    /**
     * 数据类型：INT、FLOAT、STRING、BOOLEAN等
     */
    private String dataType;

    /**
     * READ_ONLY / READ_WRITE / WRITE_ONLY
     */
    private String accessMode;

    /**
     * 单位
     */
    private String unit;

    @TableField("is_required")
    private Boolean required;

    /**
     * 最小值
     */
    private BigDecimal minValue;

    /**
     * 最大值
     */
    private BigDecimal maxValue;

    private String description;

    private Integer sortNo;

    private LocalDateTime createTime;
}