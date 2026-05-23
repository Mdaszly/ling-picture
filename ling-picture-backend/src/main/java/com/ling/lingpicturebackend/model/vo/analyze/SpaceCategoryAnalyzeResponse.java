package com.ling.lingpicturebackend.model.vo.analyze;

import lombok.Data;

import java.io.Serializable;

/**
 * 空间使用分析响应
 */
@Data
public class SpaceCategoryAnalyzeResponse implements Serializable {

    /**
     * 图片分类
     */
    private String category;


    /**
     * 当前图片数量
     */
    private Long count;


    /**
     * 分类图片总大小
     */
    private Long totalSize;

    private static final long serialVersionUID = 1L;
}
