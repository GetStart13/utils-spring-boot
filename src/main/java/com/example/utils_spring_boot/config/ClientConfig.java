package com.example.utils_spring_boot.config;

import com.example.utils_spring_boot.common.exception.client.OtherServiceClient;
import com.example.utils_spring_boot.common.exception.client.ThirdPartyClient;
import com.example.utils_spring_boot.config.properties.ThirdPartyApiClientsProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.DefaultHttpRequestRetryStrategy;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.core5.util.TimeValue;
import org.apache.hc.core5.util.Timeout;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/**
 * Springboot 调用第三方接口客户端配置最佳实践
 *
 * @version v1.0
 * @author: logicqueue
 * @date: 2026-04-18 11:05
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(ThirdPartyApiClientsProperties.class)
public class ClientConfig {

    /**
     * 保存所有手动创建的 HttpClient
     */
    private final List<CloseableHttpClient> httpClients = new ArrayList<>();

    /**
     * 创建 Client
     *
     * @param clientInterface API 客户端接口
     * @param configKey       配置 key
     * @param builder         构造器
     * @param properties      配置属性集
     * @param <T>             API 客户端接口泛型
     * @return API 客户端接口实例
     */
    private <T> T createClient(Class<T> clientInterface, String configKey,
        RestClient.Builder builder, ThirdPartyApiClientsProperties properties) {

        ThirdPartyApiClientsProperties.ServiceConfig config = properties.getConfigs()
            .get(configKey);
        if (config == null) {
            throw new IllegalArgumentException("未找到对应的第三方 API 连接配置: " + configKey);
        }

        // 默认值
        long connectTimeoutMs = Objects.requireNonNullElse(config.connectTimeout(), 5000L);
        long readTimeoutMs = Objects.requireNonNullElse(config.readTimeout(), 10000L);
        long reqTimeoutMs = Objects.requireNonNullElse(config.timeout(), 15000L);
        int retryTimes = Objects.requireNonNullElse(config.retryTimes(), 0);

        // 1. 配置 ConnectionConfig (控制 ConnectTimeout 和 SocketTimeout/ReadTimeout)
        ConnectionConfig connectionConfig = ConnectionConfig.custom()
            .setConnectTimeout(Timeout.ofMilliseconds(connectTimeoutMs))
            .setSocketTimeout(Timeout.ofMilliseconds(readTimeoutMs))
            .build();

        // 2. 配置 RequestConfig (控制 ConnectionRequestTimeout)
        RequestConfig requestConfig = RequestConfig.custom()
            .setConnectionRequestTimeout(Timeout.ofMilliseconds(reqTimeoutMs))
            .build();

        // 3. 构造 HttpClient 并注入配置
        PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager();
        connectionManager.setDefaultConnectionConfig(connectionConfig);

        CloseableHttpClient httpClient = HttpClients.custom()
            .setConnectionManager(connectionManager)
            .setDefaultRequestConfig(requestConfig)
            // 重试机制，仅针对幂等请求
            .setRetryStrategy(
                new DefaultHttpRequestRetryStrategy(retryTimes, TimeValue.ofSeconds(1L)))
            .build();

        // 加入集合托管
        this.httpClients.add(httpClient);

        // HC5
        HttpComponentsClientHttpRequestFactory hc5Factory = new HttpComponentsClientHttpRequestFactory(
            httpClient);
        // 包装缓存，防止重复读取失效
        BufferingClientHttpRequestFactory bufferingFactory = new BufferingClientHttpRequestFactory(
            hc5Factory);

        // 添加 Headers
        if (Objects.nonNull(config.headers())) {
            config.headers().forEach(builder::defaultHeader);
        }
        // 4. 构建 RestClient
        RestClient restClient = builder
            .requestFactory(bufferingFactory)
            .baseUrl(config.baseUrl())
            .defaultStatusHandler(HttpStatusCode::isError, (req, res) -> {
                // 简单记录错误日志
                String body = StreamUtils.copyToString(res.getBody(), StandardCharsets.UTF_8);
                // 截断响应，防止爆日志文件
                String snippet =
                    (body.length() > 500) ? body.substring(0, 500) + "... [truncated]" : body;

                log.error("外部调用异常 [Status: {}] [Reason: {}] [Body: {}]",
                    res.getStatusCode().value(),
                    res.getStatusText(),
                    snippet.replaceAll("[\\r\\n]", " "));

                // 重抛原生异常
                throw new RestClientResponseException(
                    "API Error", res.getStatusCode(), res.getStatusText(),
                    res.getHeaders(), body.getBytes(), null
                );
            })
            .build();

        return HttpServiceProxyFactory
            .builderFor(RestClientAdapter.create(restClient))
            .build()
            .createClient(clientInterface);
    }

    /**
     * Spring 容器销毁前，回调此方法优雅关闭所有连接池
     */
    @PreDestroy
    public void closeHttpClients() {
        for (CloseableHttpClient client : httpClients) {
            try {
                client.close();
            } catch (IOException e) {
                log.error("关闭 HttpClient 失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 第三方平台
     */
    @Bean
    public ThirdPartyClient thirdPartyClient(
        RestClient.Builder builder,
        ThirdPartyApiClientsProperties properties) {
        return createClient(ThirdPartyClient.class, "third-party-platform", builder.clone(),
            properties);
    }

    /**
     * 其它服务
     */
    @Bean
    public OtherServiceClient otherServiceClient(
        RestClient.Builder builder,
        ThirdPartyApiClientsProperties properties
    ) {
        return createClient(OtherServiceClient.class, "other-service-platform", builder.clone(),
            properties);
    }

}
