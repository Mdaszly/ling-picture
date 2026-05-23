package com.ling.lingpicturebackend.manager.websocket;

import cn.hutool.json.JSONUtil;
import com.ling.lingpicturebackend.manager.websocket.model.PictureEditOperationRecord;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 图片编辑操作记录服务
 */
@Slf4j
@Service
public class PictureEditOperationService {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * Redis 键前缀
     */
    private static final String OPERATION_RECORD_PREFIX = "picture:edit:operation:";

    /**
     * 操作记录过期时间（小时）
     */
    private static final int OPERATION_RECORD_EXPIRE_HOURS = 24;

    /**
     * 保存操作记录到 Redis
     * @param record 操作记录
     */
    public void saveOperationRecord(PictureEditOperationRecord record) {
        try {
            // 生成 Redis 键
            String key = OPERATION_RECORD_PREFIX + record.getPictureId();
            // 将操作记录序列化为 JSON 字符串
            String recordJson = JSONUtil.toJsonStr(record);
            // 添加到 Redis 列表
            redisTemplate.opsForList().rightPush(key, recordJson);
            // 设置过期时间
            redisTemplate.expire(key, OPERATION_RECORD_EXPIRE_HOURS, TimeUnit.HOURS);
        } catch (Exception e) {
            log.error("保存操作记录失败", e);
        }
    }

    /**
     * 从 Redis 获取操作记录
     * @param pictureId 图片ID
     * @return 操作记录列表
     */
    public List<PictureEditOperationRecord> getOperationRecords(Long pictureId) {
        List<PictureEditOperationRecord> records = new ArrayList<>();
        try {
            // 生成 Redis 键
            String key = OPERATION_RECORD_PREFIX + pictureId;
            // 获取列表所有元素
            List<Object> recordJsons = redisTemplate.opsForList().range(key, 0, -1);
            if (recordJsons != null) {
                // 将 JSON 字符串反序列化为操作记录对象
                for (Object recordJson : recordJsons) {
                    PictureEditOperationRecord record = JSONUtil.toBean((String) recordJson, PictureEditOperationRecord.class);
                    records.add(record);
                }
            }
        } catch (Exception e) {
            log.error("获取操作记录失败", e);
        }
        return records;
    }

    /**
     * 清理过期的操作记录
     * @param pictureId 图片ID
     */
    public void cleanExpiredRecords(Long pictureId) {
        try {
            // 生成 Redis 键
            String key = OPERATION_RECORD_PREFIX + pictureId;
            // 删除键
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.error("清理过期操作记录失败", e);
        }
    }
}
