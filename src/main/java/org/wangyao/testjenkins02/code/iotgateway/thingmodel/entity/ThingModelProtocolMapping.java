package org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 物模型与通信协议字段映射
 */
@Data
@TableName("iot_thing_model_protocol_mapping")
public class ThingModelProtocolMapping implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long thingModelId;

    private Long propertyId;

    /**
     * UPLINK / DOWNLINK
     */
    private String direction;

    /**
     * 消息类型，例如 0x01
     */
    private Integer messageType;

    /**
     * 相对于 Payload 的偏移量
     */
    private Integer payloadOffset;

    /**
     * 字节长度
     */
    private Integer byteLength;

    /**
     * UINT8 / UINT16 / UINT32
     */
    private String wireDataType;

    /**
     * BIG_ENDIAN / LITTLE_ENDIAN
     */
    private String byteOrder;

    /**
     * 数值缩放比例
     */
    private BigDecimal scaleFactor;

    /**
     * 数值偏移量
     */
    private BigDecimal addOffset;

    private LocalDateTime createTime;
}