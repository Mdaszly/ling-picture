package com.ling.lingpicturebackend.controller;

import com.ling.lingpicturebackend.common.BaseResponse;
import com.ling.lingpicturebackend.common.ResultUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
// 关键：删除 /api 前缀，因为全局已配置 context-path=/api
@RequestMapping("/")

public class HealthController {

    @GetMapping("/health") // 路径简化为 /api/health（全局前缀+当前路径）

    public BaseResponse<String> healthCheck() {
        return ResultUtils.success("ok");
    }
}
