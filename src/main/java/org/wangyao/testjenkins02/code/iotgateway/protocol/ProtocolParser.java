package org.wangyao.testjenkins02.code.iotgateway.protocol;

import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:46
 * description:
 */
public interface ProtocolParser {

    /**
     * 协议类型
     */
    String getProtocolType();

    /**
     * 将原始字节解析为统一遥测模型
     */
    DeviceTelemetry parse(byte[] data);
}