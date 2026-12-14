package org.wangyao.testjenkins02.code.iotgateway.manager;

import io.netty.channel.Channel;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.shadow.entity.DeviceShadow;
import org.wangyao.testjenkins02.code.iotgateway.shadow.service.DeviceShadowService;

import javax.annotation.Resource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:46
 * description:
 */
@Component
public class DeviceChannelManager {

    private final ConcurrentHashMap<String, DeviceSession> sessionMap =
            new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, AtomicLong> epochMap =
            new ConcurrentHashMap<>();

    @Resource
    private DeviceShadowService deviceShadowService;

    /**
     * 注册新连接
     */
    public void register(DeviceSession newSession) {

        String deviceId = newSession.getDeviceId();

        long epoch = epochMap
                .computeIfAbsent(deviceId, key -> new AtomicLong(0))
                .incrementAndGet();

        newSession.setEpoch(epoch);

        DeviceSession oldSession = sessionMap.put(deviceId, newSession);

        System.out.println(
                "设备连接注册：deviceId=" + deviceId
                        + ", epoch=" + epoch
        );

        if (oldSession != null) {

            System.out.println(
                    "设备旧连接被替换：deviceId=" + deviceId
                            + ", oldEpoch=" + oldSession.getEpoch()
                            + ", newEpoch=" + epoch
            );

            Channel oldChannel = oldSession.getChannel();

            if (oldChannel != null && oldChannel.isActive()) {
                oldChannel.close();
            }
        }

        DeviceShadow shadow =
                deviceShadowService.getShadow(deviceId);

        Map<String, Object> delta =
                deviceShadowService.calculateDelta(shadow);

        if (!delta.isEmpty()) {

            // 将差异状态发送给设备
            // 下一步实现统一设备消息下发
        }

    }

    /**
     * 判断是否为当前有效连接
     */
    public boolean isCurrentSession(DeviceSession session) {

        if (session == null) {
            return false;
        }

        DeviceSession current = sessionMap.get(session.getDeviceId());

        return current != null
                && current.getEpoch().equals(session.getEpoch());
    }

    /**
     * 注销连接
     */
    public boolean unregister(DeviceSession session) {

        if (session == null) {
            return false;
        }

        DeviceSession current = sessionMap.get(session.getDeviceId());

        if (current == null) {
            return false;
        }

        if (!current.getEpoch().equals(session.getEpoch())) {
            return false;
        }

        return sessionMap.remove(session.getDeviceId(), current);
    }

    public DeviceSession getSession(String deviceId) {
        return sessionMap.get(deviceId);
    }
}
