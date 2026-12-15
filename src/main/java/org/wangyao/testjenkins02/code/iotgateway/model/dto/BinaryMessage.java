package org.wangyao.testjenkins02.code.iotgateway.model.dto;

import lombok.Data;

/**
 *
 * @author WangYao
 * date: 2026/12/15/17:19
 * description:
 */
@Data
public class BinaryMessage {

    private Integer messageType;

    private byte[] payload;
}