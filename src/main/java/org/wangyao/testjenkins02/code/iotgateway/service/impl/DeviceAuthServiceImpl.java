package org.wangyao.testjenkins02.code.iotgateway.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceInfo;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceAuthService;

import java.util.HashMap;
import java.util.Map;

@Service
public class DeviceAuthServiceImpl implements DeviceAuthService {

    /**
     * 模拟设备注册表
     */
    private static final Map<String, DeviceInfo> DEVICE_MAP = new HashMap<>();

    /**
     * 模拟设备凭证表
     */
    private static final Map<String, String> TOKEN_MAP = new HashMap<>();

    /**
     * 初始化模拟设备数据
     */
    static {
        register("UAV001", "无人机A", "厂商A",
                "device-secret", "UAV_JSON_A");

        register("UAV002", "无人机B", "厂商B",
                "device-secret", "UAV_BINARY_B");

        register("UAV003", "无人机C", "厂商C",
                "device-secret", "UAV_JSON_C");
    }

    private static void register(String deviceId,
                                 String deviceName,
                                 String manufacturer,
                                 String token,
                                 String protocolType) {

        DeviceInfo info = new DeviceInfo();
        info.setDeviceId(deviceId);
        info.setDeviceName(deviceName);
        info.setManufacturer(manufacturer);
        info.setProtocolType(protocolType);
        info.setStatus(1);

        DEVICE_MAP.put(deviceId, info);
        TOKEN_MAP.put(deviceId, token);
    }

    @Override
    public DeviceInfo authenticate(String deviceId, String token) {

        if (!StringUtils.hasText(deviceId)
                || !StringUtils.hasText(token)) {
            return null;
        }

        DeviceInfo deviceInfo = DEVICE_MAP.get(deviceId);

        if (deviceInfo == null) {
            return null;
        }

        if (!Integer.valueOf(1).equals(deviceInfo.getStatus())) {
            return null;
        }

        String savedToken = TOKEN_MAP.get(deviceId);

        if (!token.equals(savedToken)) {
            return null;
        }

        return deviceInfo;
    }
}