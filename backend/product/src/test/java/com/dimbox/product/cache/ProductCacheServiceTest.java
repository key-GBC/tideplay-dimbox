package com.dimbox.product.cache;

import com.dimbox.product.dto.ProductDetailResponseDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductCacheServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ProductCacheService cacheService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        cacheService = new ProductCacheService(redisTemplate, objectMapper);
    }

    @Test
    void getDetail_缓存命中时不查库() {
        ProductDetailResponseDto dto = buildDto(1L, "盲盒");
        when(valueOperations.get("product:detail:1")).thenReturn(toJson(dto));

        ProductDetailResponseDto result = cacheService.getDetail(1L,
                () -> { throw new IllegalStateException("命中缓存不应查库"); });

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("盲盒");
    }

    @Test
    void getDetail_未命中时查库并回填() {
        when(valueOperations.get("product:detail:1")).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("lock:product:detail:1"), eq("1"),
                eq(10L), eq(TimeUnit.SECONDS))).thenReturn(true);

        ProductDetailResponseDto dto = buildDto(1L, "盲盒");
        AtomicInteger dbCalls = new AtomicInteger();
        ProductDetailResponseDto result = cacheService.getDetail(1L, () -> {
            dbCalls.incrementAndGet();
            return dto;
        });

        assertThat(result.getName()).isEqualTo("盲盒");
        assertThat(dbCalls.get()).isEqualTo(1);
        verify(valueOperations).set(eq("product:detail:1"), anyString(), anyLong(), eq(TimeUnit.SECONDS));
    }

    @Test
    void getDetail_查不到时空值缓存() {
        when(valueOperations.get("product:detail:1")).thenReturn(null);
        when(valueOperations.setIfAbsent(eq("lock:product:detail:1"), eq("1"),
                eq(10L), eq(TimeUnit.SECONDS))).thenReturn(true);

        ProductDetailResponseDto result = cacheService.getDetail(1L, () -> null);

        assertThat(result).isNull();
        verify(valueOperations).set(eq("product:detail:1"), eq("NULL"),
                eq(5 * 60L), eq(TimeUnit.SECONDS));
    }

    @Test
    void getDetail_抢锁失败时等待他人回填() {
        ProductDetailResponseDto dto = buildDto(1L, "盲盒");
        when(valueOperations.get("product:detail:1")).thenReturn(null, toJson(dto));
        when(valueOperations.setIfAbsent(eq("lock:product:detail:1"), eq("1"),
                eq(10L), eq(TimeUnit.SECONDS))).thenReturn(false);

        ProductDetailResponseDto result = cacheService.getDetail(1L,
                () -> { throw new IllegalStateException("抢锁失败后重试命中缓存，不应查库"); });

        assertThat(result.getId()).isEqualTo(1L);
    }

    private ProductDetailResponseDto buildDto(Long id, String name) {
        ProductDetailResponseDto dto = new ProductDetailResponseDto();
        dto.setId(id);
        dto.setName(name);
        return dto;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}