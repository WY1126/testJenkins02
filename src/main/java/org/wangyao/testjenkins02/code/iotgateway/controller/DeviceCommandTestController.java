package org.wangyao.testjenkins02.code.iotgateway.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.wangyao.testjenkins02.code.iotgateway.command.entity.DeviceCommand;
import org.wangyao.testjenkins02.code.iotgateway.command.service.DeviceCommandService;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/test/device")
@RequiredArgsConstructor
public class DeviceCommandTestController {

    private final DeviceCommandService deviceCommandService;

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
                .build();

        boolean result = deviceCommandService.sendCommand(command);

        return result ? "指令已提交发送" : "指令发送失败";
    }
}