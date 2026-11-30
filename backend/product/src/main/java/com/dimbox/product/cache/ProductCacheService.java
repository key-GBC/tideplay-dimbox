package com.dimbox.product.cache;

import com.dimbox.common.exception.BizException;
import com.dimbox.product.dto.ProductDetailResponseDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 商品详情缓存服务。
 * <p>基于 Redis 实现 Cache Aside 策略，解决缓存穿透（空值缓存）、
 * 击穿（互斥锁）与雪崩（TTL 随机抖动）三类问题。</p>
 */
@Service
@RequiredArgsConstructor
public class ProductCacheService {

    /** 商品详情缓存 key 前缀 */
    private static final String CACHE_KEY_PREFIX = "product:detail:";
    /** 防击穿互斥锁 key 前缀 */
    private static final String LOCK_KEY_PREFIX = "lock:product:detail:";
    /** 空值缓存标记，用于防穿透 */
    private static final String NULL_FLAG = "NULL";

    /** 详情缓存 TTL（秒） */
    private static final long CACHE_TTL_SECONDS = 30 * 60;
    /** 空值缓存 TTL（秒），远短于正常缓存 */
    private static final long NULL_TTL_SECONDS = 5 * 60;
    /** 互斥锁 TTL（秒），防止死锁 */
    private static final long LOCK_TTL_SECONDS = 10;
    /** 抢锁失败后重试读缓存的最大次数 */
    private static final int MAX_RETRY = 5;
    /** 重试间隔（毫秒） */
    private static final long RETRY_INTERVAL_MILLIS = 50;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 读取商品详情缓存，未命中时通过 dbLoader 查库并回填。
     *
     * @param productId 商品 id
     * @param dbLoader  查库回调，由业务层注入，保持缓存层与 Mapper 解耦
     * @return 商品详情，不存在时返回 null
     */
    public ProductDetailResponseDto getDetail(Long productId,
                                              Supplier<ProductDetailResponseDto> dbLoader) {
        String cacheKey = CACHE_KEY_PREFIX + productId;

        // 第一次读缓存：命中正常数据或空值标记直接返回
        String json = redisTemplate.opsForValue().get(cacheKey);
        if (json != null) {
            return NULL_FLAG.equals(json) ? null : deserialize(json);
        }

        // 未命中，抢互斥锁；抢锁失败则等待持有锁的线程回填缓存
        if (!tryLock(LOCK_KEY_PREFIX + productId)) {
            for (int i = 0; i < MAX_RETRY; i++) {
                sleep();
                json = redisTemplate.opsForValue().get(cacheKey);
                if (json != null) {
                    return NULL_FLAG.equals(json) ? null : deserialize(json);
                }
            }
            // 重试后仍未回填，兜底直接查库，避免请求空转
            return dbLoader.get();
        }

        try {
            // 双检：拿到锁后再查一次缓存，防止重复查库
            json = redisTemplate.opsForValue().get(cacheKey);
            if (json != null) {
                return NULL_FLAG.equals(json) ? null : deserialize(json);
            }

            ProductDetailResponseDto dto = dbLoader.get();
            if (dto == null) {
                // 空值缓存：防止不存在的数据反复击穿 DB
                redisTemplate.opsForValue().set(cacheKey, NULL_FLAG, NULL_TTL_SECONDS, TimeUnit.SECONDS);
                return null;
            }
            // TTL 加随机抖动，避免大量 key 同一时刻过期造成雪崩
            long ttl = CACHE_TTL_SECONDS + ThreadLocalRandom.current().nextInt(300);
            redisTemplate.opsForValue().set(cacheKey, serialize(dto), ttl, TimeUnit.SECONDS);
            return dto;
        } finally {
            // 无论成功或异常都释放锁
            redisTemplate.delete(LOCK_KEY_PREFIX + productId);
        }
    }

    /**
     * 删除商品详情缓存。商品/SKU 数据变更时调用，保证下次读取拿到新值。
     */
    public void evict(Long productId) {
        redisTemplate.delete(CACHE_KEY_PREFIX + productId);
    }

    /**
     * 通过 SET NX EX 抢互斥锁，成功返回 true。
     */
    private boolean tryLock(String lockKey) {
        Boolean ok = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", LOCK_TTL_SECONDS, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(ok);
    }

    /**
     * 对象序列化为 JSON 字符串。
     */
    private String serialize(ProductDetailResponseDto dto) {
        try {
            return objectMapper.writeValueAsString(dto);
        } catch (JsonProcessingException e) {
            throw new BizException(500, "缓存序列化失败");
        }
    }

    /**
     * JSON 字符串反序列化为详情对象。
     */
    private ProductDetailResponseDto deserialize(String json) {
        try {
            return objectMapper.readValue(json, ProductDetailResponseDto.class);
        } catch (JsonProcessingException e) {
            throw new BizException(500, "缓存反序列化失败");
        }
    }

    /**
     * 重试前短暂休眠。
     */
    private void sleep() {
        try {
            Thread.sleep(RETRY_INTERVAL_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
