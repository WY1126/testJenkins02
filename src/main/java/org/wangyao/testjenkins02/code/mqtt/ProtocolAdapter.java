package org.wangyao.testjenkins02.code.mqtt;

import org.wangyao.testjenkins02.code.netty.ProtocolFrame;

/**
 *
 * @author WangYao
 * date: 2026/11/26/22:25
 * description:
 */
public interface ProtocolAdapter {

    String getProtocol();

    DeviceMessage1 decode(ProtocolFrame payload);
}