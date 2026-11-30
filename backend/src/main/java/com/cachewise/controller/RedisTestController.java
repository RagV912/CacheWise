
package com.cachewise.controller;

import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class RedisTestController {

    private final StringRedisTemplate redisTemplate;

    public RedisTestController(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @GetMapping("/redis-test")
    public Map<String, String> testRedis() {

        redisTemplate.opsForValue().set(
            "cachewise:test",
            "Redis connection successful!"
        );

        String value = redisTemplate.opsForValue()
                .get("cachewise:test");

        return Map.of(
            "status", "UP",
            "redisResponse", value
        );
    }
}
