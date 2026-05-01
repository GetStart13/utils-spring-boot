package com.example.utils_spring_boot.common.exception.client;

import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * 第三方系统客户端接口
 *
 * @version v1.0
 * @author: logicqueue
 * @date: 2026-04-18 11:41
 */
@HttpExchange("/search")
public interface ThirdPartyClient {

    @GetExchange("/users")
    String testGet(@RequestParam String q);
}
