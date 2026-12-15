package org.wangyao.testjenkins02.code.iotgateway.controller;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.wangyao.testjenkins02.code.iotgateway.command.entity.DeviceCommand;
import org.wangyao.testjenkins02.code.iotgateway.command.enums.DeviceCommandStatus;
import org.wangyao.testjenkins02.code.iotgateway.command.service.DeviceCommandService;
import org.wangyao.testjenkins02.code.iotgateway.shadow.entity.DeviceShadow;
import org.wangyao.testjenkins02.code.iotgateway.shadow.service.DeviceShadowService;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/test/device")
@RequiredArgsConstructor
public class DeviceCommandTestController {

    private final DeviceCommandService deviceCommandService;

    private final DeviceShadowService deviceShadowService;

    @PostMapping("/command")
    public String sendCommand() {

        Map<String, Object> params = new HashMap<>();
        params.put("maxAltitude", 120);

        DeviceCommand command = DeviceCommand.builder()
                .commandId("10001")
                .deviceId("UAV002")
                .commandType("UPDATE_CONFIG")
                .shadowVersion(3L)
                .params(params)
                .createTime(System.currentTimeMillis())
                .status(DeviceCommandStatus.PENDING)
                .retryCount(0)
                .maxRetryCount(3)
                .timeoutMillis(10_000L)
                .lastSendTime(null)
                .build();

        boolean result = deviceCommandService.sendCommand(command);

        return result ? "指令已提交发送" : "指令发送失败";
    }

    @GetMapping("aaa")
    public void sendCommand2() {
        Map<String, Object> updates = new HashMap<>();

        updates.put("maxAltitude", 120);

        deviceShadowService.updateDesired("UAV002", updates);
    }

}