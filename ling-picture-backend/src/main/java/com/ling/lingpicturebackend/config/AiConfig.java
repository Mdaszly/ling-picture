package com.ling.lingpicturebackend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * AI服务配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "ai")
public class AiConfig {

    /**
     * AI服务类型（aliyun/自定义）
     */
    private String type = "aliyun";

    /**
     * 阿里云AccessKey ID
     */
    private String accessKeyId;

    /**
     * 阿里云AccessKey Secret
     */
    private String accessKeySecret;

    /**
     * 阿里云Endpoint
     */
    private String endpoint = "green.cn-shanghai.aliyuncs.com";

    /**
     * AI服务接口URL（自定义AI服务时使用）
     */
    private String apiUrl;

    /**
     * 是否启用AI识别
     */
    private Boolean enabled = true;
}
