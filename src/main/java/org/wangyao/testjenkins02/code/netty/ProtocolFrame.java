package org.wangyao.testjenkins02.code.netty;

/**
 *
 * @author WangYao
 * date: 2026/11/29/10:02
 * description:
 */
public class ProtocolFrame {

    private int messageType;
    private byte[] payload;

    public ProtocolFrame(int messageType, byte[] payload) {
        this.messageType = messageType;
        this.payload = payload;
    }

    public int getMessageType() {
        return messageType;
    }

    public byte[] getPayload() {
        return payload;
    }
}