package org.wangyao.testjenkins02.code.iotgateway.handler;

import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.config.DeviceChannelAttr;
import org.wangyao.testjenkins02.code.iotgateway.manager.DeviceChannelManager;
import org.wangyao.testjenkins02.code.iotgateway.model.DeviceSession;

/**
 *
 * @author WangYao
 * date: 2026/12/12/17:31
 * description:
 */
@Component
@ChannelHandler.Sharable
public class DeviceHeartbeatHandler extends ChannelInboundHandlerAdapter {

    private final DeviceChannelManager deviceChannelManager;

    public DeviceHeartbeatHandler(DeviceChannelManager deviceChannelManager) {
        this.deviceChannelManager = deviceChannelManager;
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {

        if (evt instanceof IdleStateEvent) {

            IdleStateEvent event = (IdleStateEvent) evt;

            if (event.state() == IdleState.READER_IDLE) {

                DeviceSession session = ctx.channel()
                        .attr(DeviceChannelAttr.SESSION_KEY)
                        .get();

                if (session != null && deviceChannelManager.isCurrentSession(session)) {
                    System.out.println("设备心跳超时，准备断开连接：" + session.getDeviceId());
                    ctx.close();
                    return;
                }

                // 更新时间
                if (session != null) {
                    session.refreshActiveTime();
                }
            }
        }

        super.userEventTriggered(ctx, evt);
    }
}