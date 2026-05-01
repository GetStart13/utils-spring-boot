package com.example.utils_spring_boot.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

/**
 * 第三方系统接口调用属性配置
 *
 * @version v1.0
 * @author: logicqueue
 * @date: 2026-04-18 11:24
 */
@ConfigurationProperties(prefix = "third-party-api-clients")
@Data
public class ThirdPartyApiClientsProperties {

    private Map<String, ServiceConfig> configs = new HashMap<>();

    /**
     * 第三方系统 API 调用参数配置
     *
     * @param baseUrl        URL
     * @param connectTimeout 连接超时
     * @param readTimeout    读取超时
     * @param timeout        整体超时
     * @param retryTimes     重试次数
     * @param headers        请求头
     */
    public record ServiceConfig(
        String baseUrl,
        Long connectTimeout,
        Long readTimeout,
        Long timeout,
        Integer retryTimes,
        Map<String, String> headers
    ) {

    }

}
