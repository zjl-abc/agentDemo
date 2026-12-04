package com.example.demo.Service;

import dev.langchain4j.model.output.TokenUsage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class TokenUsageService {

    private final StringRedisTemplate redis;
    private final BigDecimal inputPrice;      // 元/百万 token
    private final BigDecimal outputPrice;

    public TokenUsageService(
            StringRedisTemplate redis,
            @Value("${usage.input-price-per-million}")  BigDecimal inputPrice,
            @Value("${usage.output-price-per-million}") BigDecimal outputPrice) {
        this.redis = redis;
        this.inputPrice = inputPrice;
        this.outputPrice = outputPrice;
    }

    /** 记录一次调用的用量 */
    public void record(String sid, TokenUsage usage) {
        if (usage == null) return;                       // ← 可能为 null

        long in  = nz(usage.inputTokenCount());
        long out = nz(usage.outputTokenCount());

        String dayKey = "chat:usage:day:" + LocalDate.now();
        String sidKey = "chat:usage:sid:" + sid;

        // HINCRBY 是原子操作，并发计数不会丢
        redis.opsForHash().increment(dayKey, "in",    in);
        redis.opsForHash().increment(dayKey, "out",   out);
        redis.opsForHash().increment(dayKey, "calls", 1);

        redis.opsForHash().increment(sidKey, "in",    in);
        redis.opsForHash().increment(sidKey, "out",   out);
        redis.opsForHash().increment(sidKey, "calls", 1);

        // 统计只留 30 天，别让它无限长
        redis.expire(dayKey, Duration.ofDays(30));
        redis.expire(sidKey, Duration.ofDays(30));

        System.out.printf("[usage] sid=%s in=%d out=%d%n", sid, in, out);
    }

    /** 查今天的统计 */
    public Map<String, Object> today() {
        Map<Object, Object> raw = redis.opsForHash()
                .entries("chat:usage:day:" + LocalDate.now());

        long in    = nz(raw.get("in"));
        long out   = nz(raw.get("out"));
        long calls = nz(raw.get("calls"));

        BigDecimal cost = inputPrice.multiply(BigDecimal.valueOf(in))
                .add(outputPrice.multiply(BigDecimal.valueOf(out)))
                .divide(BigDecimal.valueOf(1_000_000), 4, RoundingMode.HALF_UP);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("date",         LocalDate.now().toString());
        result.put("calls",        calls);
        result.put("inputTokens",  in);
        result.put("outputTokens", out);
        result.put("costYuan",     cost);
        return result;
    }

    private static long nz(Integer v)  { return v == null ? 0 : v; }
    private static long nz(Object v)   { return v == null ? 0 : Long.parseLong(v.toString()); }
}