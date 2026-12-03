package org.wangyao.testjenkins02.code.netty;

/**
 *
 * @author WangYao
 * date: 2026/11/29/10:10
 * description:
 */

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.config.DeviceSerialExecutor;
import org.wangyao.testjenkins02.code.mqtt.DeviceMessage1;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapter;
import org.wangyao.testjenkins02.code.mqtt.ProtocolAdapterFactory;
import org.wangyao.testjenkins02.code.netty.service.DeviceMessageService;

import javax.annotation.Resource;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;

@Slf4j
@Component
public class DeviceMessageHandler extends SimpleChannelInboundHandler<ProtocolFrame> {

    // 注意：变量名可以不一样，但name必须和@Bean的值一致
    @Resource(name = "deviceBusinessExecutor")
    private Executor deviceBusinessExecutor;

    @Resource
    private DeviceSerialExecutor deviceSerialExecutor;


    private final ProtocolAdapterFactory adapterFactory;

    private final DeviceMessageService messageService;

    public DeviceMessageHandler(
            ProtocolAdapterFactory adapterFactory,
            DeviceMessageService messageService) {

        this.adapterFactory = adapterFactory;
        this.messageService = messageService;
    }

    /**
     * 收到完整协议帧后触发
     */
    @Override
    protected void channelRead0(
            ChannelHandlerContext ctx,
            ProtocolFrame frame) {
        log.info("收到完整协议{}",
                ctx.channel().id());

        try {
            // 1. 获取当前连接绑定的协议
            String protocol = ctx.channel()
                    .attr(DeviceChannelAttributes.PROTOCOL)
                    .get();

            log.info("收到完整协议 protocol{}", protocol);

            if (protocol == null || protocol.trim().isEmpty()) {
                log.warn("连接未绑定协议，关闭连接");
                ctx.close();
                return;
            }

            // 2. 根据协议获取对应 Adapter
            ProtocolAdapter adapter =
                    adapterFactory.getAdapter(protocol);

            // 3. 协议帧转换为统一设备消息
            DeviceMessage1 message = adapter.decode(frame);

            if (message == null) {
                log.warn("协议解析结果为空，protocol={}", protocol);
                return;
            }

            // 4. 补充当前连接的设备编号
            String deviceId = ctx.channel()
                    .attr(DeviceChannelAttributes.DEVICE_ID)
                    .get();

            if (deviceId != null) {
                message.setDeviceId(deviceId);
            }


//            messageService.handle(message);

            // 5. 交给统一业务层处理
            if (deviceBusinessExecutor == null) {
                log.error("deviceBusinessExecutor 线程池bean为null");
            }
            if (messageService == null) {
                log.error("messageService 为null！！");
            }

            deviceBusinessExecutor.execute(() -> {
                try {
                    log.info("异步处理消息，message={}", message);
                    messageService.handle(message);
                } catch (Exception e) {
                    log.error("异步处理消息异常", e);
                }
            });

            try {
                deviceSerialExecutor.execute(deviceId, () -> {
                    messageService.handle(message);
                });
            } catch (RejectedExecutionException e) {
                // 队列已满，记录日志、监控或触发可靠补偿
                log.error("设备消息队列已满，deviceId={}", deviceId, e);
            }

        } catch (Exception e) {
            log.error("设备消息处理失败，channel={}",
                    ctx.channel().id(), e);
        }
    }




    /**
     * 连接建立
     */
    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {

        log.info("设备 TCP 连接建立，channel={}",
                ctx.channel().id());

        super.channelActive(ctx);
    }

    /**
     * 连接断开
     */
    @Override
    public void channelInactive(
            ChannelHandlerContext ctx) throws Exception {

        String deviceId = ctx.channel()
                .attr(DeviceChannelAttributes.DEVICE_ID)
                .get();

        log.info("设备 TCP 连接断开，deviceId={}, channel={}",
                deviceId, ctx.channel().id());

        // TODO 后续在这里清理 DeviceSession
        // 注意：如果设备允许重连，要避免旧连接断开时
        // 把新连接的在线状态误删。

        super.channelInactive(ctx);
    }

    /**
     * Handler 异常
     */
    @Override
    public void exceptionCaught(
            ChannelHandlerContext ctx,
            Throwable cause) {

        log.error("设备连接异常，channel={}",
                ctx.channel().id(), cause);

        ctx.close();
    }
}
