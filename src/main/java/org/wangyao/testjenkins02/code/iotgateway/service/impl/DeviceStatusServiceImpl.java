package org.wangyao.testjenkins02.code.iotgateway.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceStatus;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceTelemetry;
import org.wangyao.testjenkins02.code.iotgateway.service.DeviceStatusService;

import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class DeviceStatusServiceImpl implements DeviceStatusService {

    private static final String STATUS_KEY_PREFIX = "iot:device:status:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public void updateStatus(DeviceSession session,
                             DeviceTelemetry telemetry) {

        try {
            DeviceStatus status = new DeviceStatus();

            status.setDeviceId(session.getDeviceId());
            status.setProtocolType(session.getProtocolType());
            status.setBattery(telemetry.getBattery());
            status.setAltitude(telemetry.getAltitude());
            status.setReportTime(telemetry.getReportTime());
            status.setReceiveTime(System.currentTimeMillis());
            status.setOnline(true);

            String json = objectMapper.writeValueAsString(status);

            redisTemplate.opsForValue().set(
                    STATUS_KEY_PREFIX + session.getDeviceId(),
                    json
            );

        } catch (Exception e) {
            log.error("更新设备最新状态失败，deviceId={}",
                    session.getDeviceId(), e);
        }
    }

    @Override
    public void markOffline(String deviceId) {
        try {
            String key = STATUS_KEY_PREFIX + deviceId;

            String json = redisTemplate.opsForValue().get(key);

            if (json == null) {
                return;
            }

            DeviceStatus status =
                    objectMapper.readValue(json, DeviceStatus.class);

            status.setOnline(false);

            redisTemplate.opsForValue().set(
                    key,
                    objectMapper.writeValueAsString(status)
            );

            log.info("设备已离线: {}", deviceId);

        } catch (Exception e) {
            log.error("更新设备离线状态失败: {}", deviceId, e);
        }
    }

    @Override
    public DeviceStatus getStatus(String deviceId) {
        try {
            String json = redisTemplate.opsForValue().get(
                    STATUS_KEY_PREFIX + deviceId
            );

            if (json == null) {
                return null;
            }

            return objectMapper.readValue(json, DeviceStatus.class);

        } catch (Exception e) {
            log.error("查询设备状态失败: {}", deviceId, e);
            return null;
        }
    }
    @Override
    public void updateTelemetry(
            String deviceId,
            Map<String, Object> properties,
            long reportTime) {

        long reportTimeMillis = reportTime * 1000L;

        DeviceStatus current = getStatus(deviceId);

        if (current != null
                && current.getReportTime() != null
                && reportTimeMillis <= current.getReportTime()) {

            log.warn("忽略过期遥测，deviceId={}, reportTime={}",
                    deviceId, reportTimeMillis);
            return;
        }

        DeviceStatus status = current == null
                ? new DeviceStatus()
                : current;

        status.setDeviceId(deviceId);
        status.setProperties(properties);
        status.setReportTime(reportTimeMillis);
        status.setUpdateTime(System.currentTimeMillis());

        saveStatus(status);
    }

    private void saveStatus(DeviceStatus status) {

        log.info("saveStatus 还没有定义");

    }
}