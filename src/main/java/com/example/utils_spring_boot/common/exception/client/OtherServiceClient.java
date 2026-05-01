package com.example.utils_spring_boot.common.exception.client;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import java.util.Map;

@HttpExchange("/posts")
public interface OtherServiceClient {

    @PostExchange
    String testPost(@RequestBody Map<String, String> data);
}
