package org.wangyao.testjenkins02.code.iotgateway.manager;

import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;

import java.util.concurrent.ConcurrentHashMap;

/**
 *
 * @author WangYao
 * date: 2026/12/09/09:46
 * description:
 */
@Component
public class DeviceChannelManager {

    /**
     * deviceId -> DeviceSession
     */
    private final ConcurrentHashMap<String, DeviceSession> sessionMap = new ConcurrentHashMap<>();

    /**
     * 注册设备连接
     */
    public DeviceSession register(DeviceSession newSession) {

        String deviceId = newSession.getDeviceId();

        // 替换当前设备连接
        DeviceSession oldSession = sessionMap.put(deviceId, newSession);

        // 关闭旧连接
        if (oldSession != null && oldSession.getChannel() != null && oldSession.getChannel().isActive()) {
            oldSession.getChannel().close();
        }

        return oldSession;
    }

    /**
     * 获取设备连接
     */
    public DeviceSession getSession(String deviceId) {
        return sessionMap.get(deviceId);
    }

    /**
     * 判断是否为当前有效连接
     */
    public boolean isCurrentSession(DeviceSession session) {
        if (session == null) {
            return false;
        }
        return sessionMap.get(session.getDeviceId()) == session;
    }

    /**
     * 删除设备连接
     */
    public void unregister(DeviceSession session) {
        if (session == null) {
            return;
        }
        // 只有 Map 中仍然是这个 Session，才允许删除
        sessionMap.remove(session.getDeviceId(), session);
    }

    /**
     * 获取当前连接数量
     */
    public int getOnlineCount() {
        return sessionMap.size();
    }
}
