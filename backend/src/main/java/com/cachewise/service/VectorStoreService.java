package com.cachewise.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.data.redis.connection.DefaultStringRedisConnection;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.lettuce.LettuceConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.output.ArrayOutput;
import io.lettuce.core.output.IntegerOutput;

@Service
public class VectorStoreService {

    private static final String DEFAULT_INDEX
            = "cachewise-embeddings";

    private static final int EMBEDDING_DIMENSIONS = 3072;

    private final StringRedisTemplate redisTemplate;

    private final Set<String> initializedIndexes
            = ConcurrentHashMap.newKeySet();

    public VectorStoreService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.redisTemplate.setExposeConnection(true);
    }

    // Store a vector in the default namespace.
    public Object storeVector(String id, float[] embedding) {
        return storeVector("default", id, embedding);
    }

    // Store a vector in a specific namespace.
    public Object storeVector(
            String namespace,
            String id,
            float[] embedding) {

        validateNamespace(namespace);
        validateId(id);
        validateEmbedding(embedding);

        String indexName = getIndexName(namespace);

        return redisTemplate.execute(
                (RedisCallback<Object>) connection -> {

                    LettuceConnection lettuce
                    = getLettuceConnection(connection);

                    ensureIndexExists(lettuce, indexName);

                    List<byte[]> arguments = new ArrayList<>();

                    arguments.add(bytes(indexName));
                    arguments.add(bytes(id));
                    arguments.add(bytes("VALUES"));
                    arguments.add(bytes(
                            String.valueOf(embedding.length)
                    ));

                    for (float value : embedding) {
                        arguments.add(bytes(Float.toString(value)));
                    }

                    return lettuce.execute(
                            "VECTOR.ADD",
                            new IntegerOutput<>(ByteArrayCodec.INSTANCE),
                            arguments.toArray(new byte[0][])
                    );
                }
        );
    }

    // Search the default namespace.
    public List<Map<String, Object>> searchSimilar(
            float[] embedding,
            int topK) {

        return searchSimilar("default", embedding, topK);
    }

    // Search only within the requested namespace.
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

        String indexName = getIndexName(namespace);

        return redisTemplate.execute(
                (RedisCallback<List<Map<String, Object>>>) connection -> {

                    LettuceConnection lettuce
                    = getLettuceConnection(connection);

                    ensureIndexExists(lettuce, indexName);

                    List<byte[]> arguments = new ArrayList<>();

                    arguments.add(bytes(indexName));
                    arguments.add(bytes("TOPK"));
                    arguments.add(bytes(String.valueOf(topK)));
                    arguments.add(bytes("VALUES"));
                    arguments.add(bytes(
                            String.valueOf(embedding.length)
                    ));

                    for (float value : embedding) {
                        arguments.add(bytes(Float.toString(value)));
                    }

                    Object response = lettuce.execute(
                            "VECTOR.QUERY",
                            new ArrayOutput<>(ByteArrayCodec.INSTANCE),
                            arguments.toArray(new byte[0][])
                    );

                    List<Map<String, Object>> results
                    = new ArrayList<>();

                    if (!(response instanceof List<?> rawResults)) {
                        return results;
                    }

                    for (Object item : rawResults) {

                        if (!(item instanceof List<?> pair)
                        || pair.size() < 2) {
                            continue;
                        }

                        String id = toText(pair.get(0));
                        double score = toDouble(pair.get(1));

                        results.add(Map.of(
                                "id", id,
                                "score", score
                        ));
                    }

                    return results;
                }
        );
    }

    // Create the namespace-specific index if it does not exist.
    private void ensureIndexExists(
            LettuceConnection connection,
            String indexName) {
        if (initializedIndexes.contains(indexName)) {
            return;
        }

        List<byte[]> arguments = List.of(
                bytes(indexName),
                bytes("DIM"),
                bytes(String.valueOf(EMBEDDING_DIMENSIONS)),
                bytes("METRIC"),
                bytes("COSINE"),
                bytes("EXISTSOK")
        );

        connection.execute(
                "VECTOR.CREATE",
                new IntegerOutput<>(ByteArrayCodec.INSTANCE),
                arguments.toArray(new byte[0][])
        );

        initializedIndexes.add(indexName);
    }

    // Generate a safe, deterministic index name.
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

    private LettuceConnection getLettuceConnection(
            RedisConnection connection) {

        RedisConnection actualConnection = connection;

        if (connection instanceof DefaultStringRedisConnection stringConnection) {
            actualConnection = stringConnection.getDelegate();
        }

        if (!(actualConnection instanceof LettuceConnection lettuceConnection)) {
            throw new IllegalStateException(
                    "Unable to access the underlying Lettuce connection"
            );
        }

        return lettuceConnection;
    }

    private String toText(Object value) {

        if (value instanceof byte[] bytes) {
            return new String(bytes, StandardCharsets.UTF_8);
        }

        return String.valueOf(value);
    }

    private double toDouble(Object value) {

        if (value instanceof Number number) {
            return number.doubleValue();
        }

        return Double.parseDouble(toText(value));
    }

    private byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
