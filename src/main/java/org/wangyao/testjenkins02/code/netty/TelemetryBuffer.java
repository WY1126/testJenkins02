package org.wangyao.testjenkins02.code.netty;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 *
 * @author WangYao
 * date: 2026/12/02/22:45
 * description: 遥测信号缓冲区
 */


@Component
public class TelemetryBuffer {

    private final ConcurrentHashMap<String, DeviceTelemetry> buffer = new ConcurrentHashMap<>();

    /**
     * 写入最新遥测。
     * 只有更新的数据才会替换旧数据。
     */
    public void offer(DeviceTelemetry telemetry) {

        String deviceId = telemetry.getDeviceId();

        buffer.compute(deviceId, (key, oldValue) -> {

            if (oldValue == null) {
                return telemetry;
            }

            // 优先比较设备序列号
            if (telemetry.getSeq() > oldValue.getSeq()) {
                return telemetry;
            }

            // 序列号相同或不可用时，比较时间戳
            if (telemetry.getSeq() == oldValue.getSeq()
                    && telemetry.getTimestamp()
                    > oldValue.getTimestamp()) {
                return telemetry;
            }

            return oldValue;
        });
    }

    /**
     * 取出当前缓冲区中的遥测快照。
     *
     * 使用条件删除，避免删除并发写入的新数据。
     */
    public List<DeviceTelemetry> drain() {

        List<DeviceTelemetry> result = new ArrayList<>();

        for (ConcurrentHashMap.Entry<String, DeviceTelemetry> entry : buffer.entrySet()) {

            String deviceId = entry.getKey();
            DeviceTelemetry telemetry = entry.getValue();

            // 只有当前值仍是该遥测时才删除
            if (buffer.remove(deviceId, telemetry)) {
                result.add(telemetry);
            }
        }

        return result;
    }

    public int size() {
        return buffer.size();
    }
}
