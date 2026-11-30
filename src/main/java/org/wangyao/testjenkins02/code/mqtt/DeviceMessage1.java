package org.wangyao.testjenkins02.code.mqtt;

import lombok.Data;

/**
 *
 * @author WangYao
 * date: 2026/11/26/22:26
 * description:
 */
@Data
public class DeviceMessage1 {

    private String deviceId;

    private int messageType;

    private byte[] payload;

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public int getMessageType() {
        return messageType;
    }

    public void setMessageType(int messageType) {
        this.messageType = messageType;
    }

    public byte[] getPayload() {
        return payload;
    }

    public void setPayload(byte[] payload) {
        this.payload = payload;
    }
}