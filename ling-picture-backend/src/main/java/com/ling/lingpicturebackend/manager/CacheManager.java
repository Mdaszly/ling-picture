package com.ling.lingpicturebackend.manager;

import cn.hutool.json.JSONUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;

import java.util.concurrent.TimeUnit;

/**
 * 通用缓存管理器
 * 支持任意业务类型（图片、商品、小说、金融数据等）的多级缓存策略
 * 
 * 核心功能：
 * 1. 多级缓存：本地缓存（Caffeine） + 分布式缓存（Redis）
 * 2. 解决缓存击穿：使用互斥锁防止热点数据过期时大量请求打到数据库
 * 3. 解决缓存穿透：缓存空值，防止频繁查询不存在的数据
 * 4. 解决缓存雪崩：随机过期时间，避免大量缓存同时失效
 */
@Slf4j
@Component
public class CacheManager {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 缓存总开关（从配置文件读取）
     * false = 关闭缓存，直接查询数据库
     * true = 启用多级缓存（本地 + Redis）
     */
    @Value("${cache.enabled:false}")
    private boolean cacheEnabled;

    /**
     * 检查缓存是否启用，未启用时记录日志
     * @return true=已启用，false=未启用
     */
    private boolean checkCacheEnabled() {
        if (!cacheEnabled) {
            log.debug("[缓存已关闭] 跳过缓存操作");
        }
        return cacheEnabled;
    }

    /**
     * 本地缓存（Caffeine）
     * 特点：速度快，但只在当前服务器实例有效
     */
    private final Cache<String, String> LOCAL_CACHE =
            Caffeine.newBuilder()
                    .initialCapacity(1024)
                    .expireAfterWrite(5L, TimeUnit.MINUTES)
                    .maximumSize(10000L)
                    .build();

    /**
     * 空值缓存标记（解决缓存穿透问题）
     * 当数据库查询结果为空时，缓存这个特殊值，防止重复查询不存在的数据
     */
    private static final String EMPTY_CACHE_VALUE = "__EMPTY__";

    /**
     * 互斥锁 Key 前缀（解决缓存击穿问题）
     */
    private static final String MUTEX_LOCK_PREFIX = "cache:lock:";

    /**
     * 热点数据缓存时间（秒）- 解决缓存击穿
     */
    private static final int HOT_DATA_EXPIRE_TIME = 3600;

    /**
     * 普通数据缓存时间范围（秒）- 解决缓存雪崩
     */
    private static final int NORMAL_CACHE_MIN_TIME = 300;
    private static final int NORMAL_CACHE_MAX_TIME = 600;

    /**
     * 互斥锁过期时间（秒），防止死锁
     */
    private static final int LOCK_EXPIRE_TIME = 30;

    // ==================== 基础缓存操作方法 ====================

    /**
     * 构建缓存 Key
     *
     * @param prefix 缓存前缀（用于区分不同业务，如 picture、product、novel）
     * @param queryObject 查询条件对象
     * @return 缓存 Key
     */
    public String buildCacheKey(String prefix, Object queryObject) {
        String queryCondition = JSONUtil.toJsonStr(queryObject);
        String hashKey = DigestUtils.md5DigestAsHex(queryCondition.getBytes());
        return prefix + ":" + hashKey;
    }

    /**
     * 查询本地缓存（受开关控制）
     */
    public String getFromLocalCache(String cacheKey) {
        if (!checkCacheEnabled()) {
            return null;
        }
        return LOCAL_CACHE.getIfPresent(cacheKey);
    }

    /**
     * 查询 Redis 缓存（受开关控制）
     */
    public String getFromRedis(String cacheKey) {
        if (!checkCacheEnabled()) {
            return null;
        }
        try {
            ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
            return valueOps.get(cacheKey);
        } catch (Exception e) {
            log.error("[Redis查询失败] Key: {}, 原因: {}", cacheKey, e.getMessage());
            return null;
        }
    }

    /**
     * 写入本地缓存（受开关控制）
     */
    public void putToLocalCache(String cacheKey, String value) {
        if (!checkCacheEnabled()) {
            return;
        }
        LOCAL_CACHE.put(cacheKey, value);
    }

    /**
     * 写入 Redis 缓存（受开关控制）
     *
     * @param isHotData 是否为热点数据（热点数据使用更长过期时间）
     */
    public void putToRedis(String cacheKey, String value, boolean isHotData) {
        if (!checkCacheEnabled()) {
            return;
        }
        try {
            ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
            int expireTime;
            
            if (isHotData) {
                // 热点数据：设置超长过期时间（解决缓存击穿）
                expireTime = HOT_DATA_EXPIRE_TIME;
                log.info("[热点数据缓存] Key: {}, 过期时间: {} 秒", cacheKey, expireTime);
            } else {
                // 普通数据：随机过期时间（解决缓存雪崩）
                expireTime = NORMAL_CACHE_MIN_TIME + (int) (Math.random() * (NORMAL_CACHE_MAX_TIME - NORMAL_CACHE_MIN_TIME));
            }
            
            valueOps.set(cacheKey, value, expireTime, TimeUnit.SECONDS);
            log.info("[Redis缓存写入成功] Key: {}, 过期时间: {} 秒", cacheKey, expireTime);
        } catch (Exception e) {
            log.error("[Redis缓存写入失败] Key: {}, 原因: {}", cacheKey, e.getMessage());
        }
    }

    /**
     * 将对象序列化为 JSON 字符串
     */
    public String serialize(Object obj) {
        return JSONUtil.toJsonStr(obj);
    }

    /**
     * 将 JSON 字符串反序列化为指定类型
     */
    public <T> T deserialize(String jsonValue, Class<T> clazz) {
        // 如果是空值标记，返回 null
        if (EMPTY_CACHE_VALUE.equals(jsonValue)) {
            return null;
        }
        return JSONUtil.toBean(jsonValue, clazz);
    }

    // ==================== 互斥锁操作（解决缓存击穿） ====================

    /**
     * 尝试获取分布式锁（受开关控制）
     * 使用 Redis 的 SETNX 命令实现分布式锁
     */
    public boolean tryLock(String lockKey) {
        if (!checkCacheEnabled()) {
            return false;
        }
        try {
            ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
            // SETNX：只有当 Key 不存在时才设置值
            Boolean success = valueOps.setIfAbsent(lockKey, "1", LOCK_EXPIRE_TIME, TimeUnit.SECONDS);
            return success != null && success;
        } catch (Exception e) {
            log.error("[获取互斥锁失败] Key: {}", lockKey, e);
            return false;
        }
    }

    /**
     * 释放分布式锁（受开关控制）
     */
    public void releaseLock(String lockKey) {
        if (!checkCacheEnabled()) {
            return;
        }
        try {
            stringRedisTemplate.delete(lockKey);
            log.debug("[互斥锁释放] Key: {}", lockKey);
        } catch (Exception e) {
            log.error("[释放互斥锁失败] Key: {}", lockKey, e);
        }
    }

    // ==================== 缓存清除操作 ====================

    /**
     * 清除指定 Key 的缓存（受开关控制）
     */
    public void invalidateCache(String cacheKey) {
        if (!checkCacheEnabled()) {
            return;
        }
        LOCAL_CACHE.invalidate(cacheKey);
        stringRedisTemplate.delete(cacheKey);
        log.info("[缓存清除] Key: {}", cacheKey);
    }

    /**
     * 批量清除缓存（根据前缀）（受开关控制）
     */
    public void invalidateCacheByPrefix(String prefix) {
        if (!checkCacheEnabled()) {
            return;
        }
        LOCAL_CACHE.asMap().keySet().removeIf(key -> key.startsWith(prefix));
        stringRedisTemplate.keys(prefix + "*").forEach(stringRedisTemplate::delete);
        log.info("[批量清除缓存] 前缀: {}", prefix);
    }

    /**
     * 获取缓存开关状态
     */
    public boolean isCacheEnabled() {
        return cacheEnabled;
    }
}
