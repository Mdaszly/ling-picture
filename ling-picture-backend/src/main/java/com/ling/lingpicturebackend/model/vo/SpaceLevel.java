package com.ling.lingpicturebackend.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 空间级别封装类（用于前端展示）
 */
@Data
@AllArgsConstructor
public class SpaceLevel {

    /**
     * 空间级别值：0-普通版 1-专业版 2-旗舰版
     */
    private int value;

    /**
     * 空间级别文本描述
     */
    private String text;

    /**
     * 最大图片数量
     */
    private long maxCount;

    /**
     * 最大图片总大小（字节）
     */
    private long maxSize;
}
