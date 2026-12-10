package org.wangyao.testjenkins02.code.iotgateway.config;

import io.netty.util.AttributeKey;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;

/**
 *
 * @author WangYao
 * date: 2026/12/09/15:38
 * description:
 */
public final class DeviceChannelAttr {

    private DeviceChannelAttr() {
    }

    public static final AttributeKey<DeviceSession> SESSION_KEY =
            AttributeKey.valueOf("DEVICE_SESSION");
}