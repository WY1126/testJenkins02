package org.wangyao.testjenkins02.code.iotgateway.thingmodel.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * IoT设备
 */
@Data
@TableName("iot_device")
public class Device implements Serializable {

    private static final long serialVersionUID = 1L;

//    @TableId(type = IdType.AUTO)
//    private Long id;

    /**
     * 产品唯一标识
     */
    private String productId;

    /**
     * 物模型ID
     */
    private String thingModelId;

    /**
     * 设备ID
     */
    private String deviceId;

    /**
     * 协议类型
     */
    private String protocol_type;

}