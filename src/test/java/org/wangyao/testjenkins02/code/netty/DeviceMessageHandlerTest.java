package org.wangyao.testjenkins02.code.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.Test;
import org.wangyao.testjenkins02.code.mqtt.DeviceMessage1;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapter;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapterFactory;
import org.wangyao.testjenkins02.code.netty.service.DeviceMessageService;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DeviceMessageHandlerTest {

    private final ProtocolAdapterFactory adapterFactory =
            mock(ProtocolAdapterFactory.class);

    private final ProtocolAdapter adapter =
            mock(ProtocolAdapter.class);

    private final DeviceMessageService messageService =
            mock(DeviceMessageService.class);

    @Test
    void handleProtocolFrameInvokesService() {
        byte[] payload =
                "{\"deviceId\":\"uav-1\"}".getBytes(StandardCharsets.UTF_8);

        DeviceMessage1 decoded = new DeviceMessage1();
        decoded.setMessageType(1);
        decoded.setPayload(payload);

        when(adapterFactory.getAdapter("TCP-UAV-V1"))
                .thenReturn(adapter);
        when(adapter.decode(any(ProtocolFrame.class)))
                .thenReturn(decoded);

        EmbeddedChannel channel = new EmbeddedChannel(
                new DeviceMessageHandlerB(adapterFactory, messageService)
        );
        channel.attr(DeviceChannelAttributes.PROTOCOL)
                .set("TCP-UAV-V1");
        channel.attr(DeviceChannelAttributes.DEVICE_ID)
                .set("uav-1");

        ProtocolFrame frame = new ProtocolFrame(1, payload);
        channel.writeInbound(frame);

        verify(adapterFactory).getAdapter("TCP-UAV-V1");
        verify(adapter).decode(frame);
        assertEquals("uav-1", decoded.getDeviceId());
        verify(messageService).handle(decoded);
        channel.finish();
    }

    @Test
    void nullProtocolDoesNotCallService() {
        EmbeddedChannel channel = new EmbeddedChannel(
                new DeviceMessageHandlerB(adapterFactory, messageService)
        );

        // 未绑定协议
        channel.writeInbound(new ProtocolFrame(1, new byte[0]));

        verifyNoInteractions(adapterFactory, adapter, messageService);
        channel.finish();
    }
}