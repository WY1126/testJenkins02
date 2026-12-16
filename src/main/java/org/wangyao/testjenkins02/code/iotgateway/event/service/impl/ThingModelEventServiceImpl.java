package org.wangyao.testjenkins02.code.iotgateway.event.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.wangyao.testjenkins02.code.iotgateway.event.entity.DeviceEventMessage;
import org.wangyao.testjenkins02.code.iotgateway.event.entity.DeviceEventRecord;
import org.wangyao.testjenkins02.code.iotgateway.event.mapper.DeviceEventMapper;
import org.wangyao.testjenkins02.code.iotgateway.event.service.ThingModelEventService;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Map;

/**
 *
 * @author WangYao
 * date: 2026/12/16/17:26
 * description:
 */
@Slf4j
@Service
public class ThingModelEventServiceImpl
        implements ThingModelEventService {

    @Resource
    private DeviceEventMapper deviceEventMapper;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public boolean handleEvent(DeviceEventMessage event) {

        if (event == null
                || !StringUtils.hasText(event.getDeviceId())
                || event.getEventId() == null
                || event.getEventCode() == null
                || event.getLevel() == null
                || event.getEventTime() == null) {

            log.warn("设备事件参数不完整");
            return false;
        }

        try {
            // 1. 将事件参数 Map 转换为 JSON 字符串
            Map<String, Object> eventData = event.getEventData();

            String eventDataJson = objectMapper.writeValueAsString(
                    eventData == null
                            ? Collections.<String, Object>emptyMap()
                            : eventData
            );

            // 2. 构建数据库实体
            DeviceEventRecord record = new DeviceEventRecord();

            record.setDeviceId(event.getDeviceId());
            record.setEventId(event.getEventId());
            record.setEventCode(event.getEventCode());
            record.setEventIdentifier(event.getEventIdentifier());
            record.setEventLevel(event.getLevel());
            record.setEventTime(event.getEventTime());
            record.setEventDataJson(eventDataJson);

            // 3. 执行幂等插入
            int rows = deviceEventMapper.insertIgnore(record);

            if (rows == 1) {
                log.info("设备事件保存成功，deviceId={}, eventId={}",
                        event.getDeviceId(), event.getEventId());

                return true;
            }

            if (rows == 0) {
                log.info("重复设备事件，忽略本次插入，deviceId={}, eventId={}",
                        event.getDeviceId(), event.getEventId());

                // 已经存在，仍然视为处理成功
                return true;
            }

            log.error("设备事件插入返回异常结果，rows={}, deviceId={}, eventId={}",
                    rows, event.getDeviceId(), event.getEventId());

            return false;

        } catch (Exception e) {
            log.error("设备事件持久化失败，deviceId={}, eventId={}",
                    event.getDeviceId(), event.getEventId(), e);

            return false;
        }
    }
}