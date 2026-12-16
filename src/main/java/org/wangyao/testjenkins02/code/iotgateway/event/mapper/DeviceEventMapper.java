package org.wangyao.testjenkins02.code.iotgateway.event.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.data.repository.query.Param;
import org.wangyao.testjenkins02.code.iotgateway.event.entity.DeviceEventRecord;

/**
 *
 * @author WangYao
 * date: 2026/12/16/17:21
 * description:
 */
@Mapper
public interface DeviceEventMapper {

    /**
     * 插入事件。
     *
     * 如果相同 device_id、event_id 已经存在，
     * 则忽略本次插入，不产生重复记录。
     *
     * @return 1：插入成功
     *         0：重复事件，未插入
     */
    @Insert(
            "INSERT INTO iot_device_event (" +
                    "device_id, event_id, event_code, event_identifier, " +
                    "event_level, event_time, event_data" +
                    ") VALUES (" +
                    "#{record.deviceId}, " +
                    "#{record.eventId}, " +
                    "#{record.eventCode}, " +
                    "#{record.eventIdentifier}, " +
                    "#{record.eventLevel}, " +
                    "#{record.eventTime}, " +
                    "CAST(#{record.eventDataJson} AS JSONB)" +
                    ") " +
                    "ON CONFLICT (device_id, event_id) DO NOTHING"
    )
    int insertIgnore(@Param("record") DeviceEventRecord record);
}