package com.example.utils_spring_boot.common.exception.client;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.util.Map;

@SpringBootTest
class ThirdPartyClientTest {

    @Autowired
    ThirdPartyClient thirdPartyClient;
    @Autowired
    OtherServiceClient otherServiceClient;

    @Test
    void testGet() {
        String s = thirdPartyClient.testGet("location:guangxi");
        System.out.println(s);
    }

    @Test
    void testPost() {
        Map<String, String> params = Map.ofEntries(
            Map.entry("email", "eve.holt@reqres.in"),
            Map.entry("password", "cityslicka")
        );
        String result = otherServiceClient.testPost(params);
        System.out.println("Token: " + result);
    }
}