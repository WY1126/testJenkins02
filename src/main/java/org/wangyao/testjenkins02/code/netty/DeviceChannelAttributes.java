package org.wangyao.testjenkins02.code.netty;

/**
 *
 * @author WangYao
 * date: 2026/11/29/10:08
 * description:
 */

import io.netty.util.AttributeKey;

public final class DeviceChannelAttributes {

    private DeviceChannelAttributes() {
    }

    /**
     * 当前连接绑定的设备协议
     */
    public static final AttributeKey<String> PROTOCOL =
            AttributeKey.valueOf("deviceProtocol");

    /**
     * 当前连接绑定的设备编号
     */
    public static final AttributeKey<String> DEVICE_ID =
            AttributeKey.valueOf("deviceId");
}
