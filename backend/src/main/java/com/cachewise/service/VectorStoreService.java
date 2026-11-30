package com.cachewise.service;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class VectorStoreService {

    private static final String DEFAULT_INDEX = "cachewise-embeddings";
    private static final int EMBEDDING_DIMENSIONS = 3072;
    private static final String VECTOR_FIELD = "embedding";
    private static final String KEY_PREFIX = "cachewise-vector:";

    private final StringRedisTemplate redisTemplate;

    public VectorStoreService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public Object storeVector(String id, float[] embedding) {
        return storeVector("default", id, embedding);
    }

    public Object storeVector(
            String namespace,
            String id,
            float[] embedding) {

        validateNamespace(namespace);
        validateId(id);
        validateEmbedding(embedding);

        String indexName = getIndexName(namespace);
        String key = getKeyPrefix(indexName) + id;
        byte[] vectorBlob = serializeEmbedding(embedding);

        return redisTemplate.execute(
                (RedisCallback<Object>) connection -> {

                    Boolean stored = connection.hashCommands().hSet(
                            bytes(key),
                            bytes(VECTOR_FIELD),
                            vectorBlob
                    );

                    return Boolean.TRUE.equals(stored);
                }
        );
    }

    public List<Map<String, Object>> searchSimilar(
            float[] embedding,
            int topK) {

        return searchSimilar("default", embedding, topK);
    }

    public List<Map<String, Object>> searchSimilar(
            String namespace,
            float[] embedding,
            int topK) {

        validateNamespace(namespace);
        validateEmbedding(embedding);

        if (topK < 1 || topK > 1000) {
            throw new IllegalArgumentException(
                    "topK must be between 1 and 1000"
            );
        }

        String keyPrefix = getKeyPrefix(getIndexName(namespace));
        byte[] pattern = bytes(keyPrefix + "*");

        return redisTemplate.execute(
                (RedisCallback<List<Map<String, Object>>>) connection -> {

                    Set<byte[]> keys
                    = connection.keyCommands().keys(pattern);

                    List<Map<String, Object>> results
                    = new ArrayList<>();

                    if (keys == null || keys.isEmpty()) {
                        return results;
                    }

                    for (byte[] keyBytes : keys) {

                        byte[] storedEmbedding
                        = connection.hashCommands().hGet(
                                keyBytes,
                                bytes(VECTOR_FIELD)
                        );

                        if (storedEmbedding == null) {
                            continue;
                        }

                        float[] candidate
                        = deserializeEmbedding(storedEmbedding);

                        if (candidate == null) {
                            continue;
                        }

                        double similarity
                        = cosineSimilarity(embedding, candidate);

                        String documentKey
                        = new String(
                                keyBytes,
                                StandardCharsets.UTF_8
                        );

                        String id = documentKey.substring(
                                keyPrefix.length()
                        );

                        results.add(Map.of(
                                "id", id,
                                "score", similarity
                        ));
                    }

                    results.sort(
                            Comparator.comparingDouble(
                                    result -> -((Number) result.get("score"))
                                            .doubleValue()
                            )
                    );

                    if (results.size() > topK) {
                        return new ArrayList<>(
                                results.subList(0, topK)
                        );
                    }

                    return results;
                }
        );
    }

    private double cosineSimilarity(float[] first, float[] second) {

        double dotProduct = 0.0;
        double firstNorm = 0.0;
        double secondNorm = 0.0;

        for (int i = 0; i < first.length; i++) {

            dotProduct += (double) first[i] * second[i];

            firstNorm += (double) first[i] * first[i];

            secondNorm += (double) second[i] * second[i];
        }

        if (firstNorm == 0.0 || secondNorm == 0.0) {
            return 0.0;
        }

        return dotProduct
                / (Math.sqrt(firstNorm) * Math.sqrt(secondNorm));
    }

    private String getIndexName(String namespace) {

        if ("default".equals(namespace)) {
            return DEFAULT_INDEX;
        }

        try {
            MessageDigest digest
                    = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    namespace.getBytes(StandardCharsets.UTF_8)
            );

            return "cachewise-embeddings-"
                    + HexFormat.of().formatHex(hash, 0, 12);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "Unable to generate namespace index",
                    exception
            );
        }
    }

    private String getKeyPrefix(String indexName) {
        return KEY_PREFIX + indexName + ":";
    }

    private byte[] serializeEmbedding(float[] embedding) {

        ByteBuffer buffer = ByteBuffer
                .allocate(embedding.length * Float.BYTES)
                .order(ByteOrder.LITTLE_ENDIAN);

        for (float value : embedding) {
            buffer.putFloat(value);
        }

        return buffer.array();
    }

    private float[] deserializeEmbedding(byte[] data) {

        if (data == null
                || data.length != EMBEDDING_DIMENSIONS * Float.BYTES) {
            return null;
        }

        ByteBuffer buffer = ByteBuffer
                .wrap(data)
                .order(ByteOrder.LITTLE_ENDIAN);

        float[] embedding = new float[EMBEDDING_DIMENSIONS];

        for (int i = 0; i < embedding.length; i++) {
            embedding[i] = buffer.getFloat();
        }

        return embedding;
    }

    private void validateNamespace(String namespace) {

        if (namespace == null
                || namespace.isBlank()
                || namespace.length() > 180) {

            throw new IllegalArgumentException(
                    "Namespace must contain between 1 and 180 characters"
            );
        }
    }

    private void validateId(String id) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Vector ID cannot be empty"
            );
        }
    }

    private void validateEmbedding(float[] embedding) {

        if (embedding == null
                || embedding.length != EMBEDDING_DIMENSIONS) {

            throw new IllegalArgumentException(
                    "Expected an embedding with 3072 dimensions"
            );
        }
    }

    private byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
