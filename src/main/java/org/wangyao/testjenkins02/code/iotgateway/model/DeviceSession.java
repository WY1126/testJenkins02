package org.wangyao.testjenkins02.code.iotgateway.model;

import io.netty.channel.Channel;
import lombok.Builder;
import lombok.Data;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:46
 * description:
 */
@Data
@Builder
public class DeviceSession {

    private String protocolType;

    /**
     * 设备唯一标识
     */
    private String deviceId;

    /**
     * Netty Channel
     */
    private Channel channel;

    /**
     * 连接建立时间
     */
    private long connectTime;

    /**
     * 最近一次收到数据的时间
     */
    private long lastActiveTime;

    /**
     * 连接状态
     */
    private boolean authenticated;

    /**
     * 连接版本号
     */
    private Long epoch;

    public void refreshActiveTime() {
        this.lastActiveTime = System.currentTimeMillis();
    }
}