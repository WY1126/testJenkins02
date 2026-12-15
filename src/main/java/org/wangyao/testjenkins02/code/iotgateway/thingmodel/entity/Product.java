package org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * IoT产品
 */
@Data
@TableName("iot_product")
public class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 产品唯一标识
     */
    private String productKey;

    /**
     * 产品名称
     */
    private String productName;

    /**
     * 通信协议类型
     */
    private String protocolType;

    /**
     * 产品描述
     */
    private String description;

    /**
     * ENABLED / DISABLED
     */
    private String status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}