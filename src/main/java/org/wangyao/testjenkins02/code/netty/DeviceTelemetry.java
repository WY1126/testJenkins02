package org.wangyao.testjenkins02.code.netty;

/**
 *
 * @author WangYao
 * date: 2026/12/02/22:44
 * description: 遥测信号
 */
public class DeviceTelemetry {

    private final String deviceId;
    private final long timestamp;
    private final long seq;
    private final double longitude;
    private final double latitude;
    private final double battery;

    public DeviceTelemetry(
            String deviceId,
            long timestamp,
            long seq,
            double longitude,
            double latitude,
            double battery) {
        this.deviceId = deviceId;
        this.timestamp = timestamp;
        this.seq = seq;
        this.longitude = longitude;
        this.latitude = latitude;
        this.battery = battery;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public long getSeq() {
        return seq;
    }

    public double getLongitude() {
        return longitude;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getBattery() {
        return battery;
    }
}