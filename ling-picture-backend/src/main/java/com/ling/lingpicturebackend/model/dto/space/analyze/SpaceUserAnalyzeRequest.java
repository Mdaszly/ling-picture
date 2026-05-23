package com.ling.lingpicturebackend.model.dto.space.analyze;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 空间用户分析请求
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SpaceUserAnalyzeRequest extends SpaceAnalyzeRequest {

    /**
     * 用户 id
     */
    private Long userId;

    /**
     * 时间维度：day-每日、week-每周、month-每月
     */
    private String timeDimension;
}
