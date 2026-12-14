package org.wangyao.testjenkins02.code.iotgateway.shadow.test;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.wangyao.testjenkins02.code.iotgateway.shadow.entity.DeviceShadow;
import org.wangyao.testjenkins02.code.iotgateway.shadow.service.DeviceShadowService;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 *
 * @author WangYao
 * date: 2026/12/13/17:37
 * description:
 */
@Component
public class ShadowTestRunner implements CommandLineRunner {

    @Resource
    private DeviceShadowService deviceShadowService;

    @Override
    public void run(String... args) {

        String deviceId = "UAV001";

        // 1. 平台设置期望状态
        Map<String, Object> desired = new HashMap<>();

        desired.put("maxAltitude", 120);
        desired.put("autoPatrol", true);

        deviceShadowService.updateDesired(
                deviceId,
                desired
        );

        // 2. 模拟设备实际上报状态
        Map<String, Object> reported = new HashMap<>();

        reported.put("maxAltitude", 100);
        reported.put("autoPatrol", false);

        deviceShadowService.updateReported(
                deviceId,
                reported
        );

        // 3. 计算状态差异
        DeviceShadow shadow = deviceShadowService.getShadow(deviceId);

        Map<String, Object> delta = deviceShadowService.calculateDelta(shadow);

        System.out.println("设备影子：" + shadow);

        System.out.println("设备状态差异：" + delta);
    }
}