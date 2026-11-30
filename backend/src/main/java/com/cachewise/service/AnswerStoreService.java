package com.cachewise.service;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class AnswerStoreService {

    private static final String KEY_PREFIX = "cachewise:answer:";

    private final StringRedisTemplate redisTemplate;
    private final long ttlSeconds;

    public AnswerStoreService(
            StringRedisTemplate redisTemplate,
            @Value("${cachewise.cache.ttl-seconds:3600}") long ttlSeconds) {

        this.redisTemplate = redisTemplate;
        this.ttlSeconds = ttlSeconds;

        if (ttlSeconds <= 0) {
            throw new IllegalArgumentException(
                    "Cache TTL must be greater than zero"
            );
        }
    }

    // Store an answer in the default namespace.
    public void storeAnswer(String id, String answer) {
        storeAnswer("default", id, answer);
    }

    // Store an answer in a specific namespace.
    public void storeAnswer(
            String namespace,
            String id,
            String answer) {

        validateNamespace(namespace);
        validateId(id);

        if (answer == null || answer.isBlank()) {
            throw new IllegalArgumentException(
                    "Answer cannot be empty"
            );
        }

        redisTemplate.opsForValue().set(
                getKey(namespace, id),
                answer,
                Duration.ofSeconds(ttlSeconds)
        );
    }

    // Retrieve an answer from the default namespace.
    public String getAnswer(String id) {
        return getAnswer("default", id);
    }

    // Retrieve an answer from a specific namespace.
    public String getAnswer(String namespace, String id) {

        validateNamespace(namespace);
        validateId(id);

        return redisTemplate.opsForValue().get(
                getKey(namespace, id)
        );
    }

    // Delete an answer from the default namespace.
    public boolean deleteAnswer(String id) {
        return deleteAnswer("default", id);
    }

    // Delete an answer from a specific namespace.
    public boolean deleteAnswer(String namespace, String id) {

        validateNamespace(namespace);
        validateId(id);

        return Boolean.TRUE.equals(
                redisTemplate.delete(getKey(namespace, id))
        );
    }

    private String getKey(String namespace, String id) {
        return KEY_PREFIX + namespace + ":" + id;
    }

    private void validateNamespace(String namespace) {

        if (namespace == null
                || namespace.isBlank()
                || namespace.length() > 128) {

            throw new IllegalArgumentException(
                    "Namespace must contain between 1 and 128 characters"
            );
        }
    }

    private void validateId(String id) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Cache ID cannot be empty"
            );
        }
    }
}
