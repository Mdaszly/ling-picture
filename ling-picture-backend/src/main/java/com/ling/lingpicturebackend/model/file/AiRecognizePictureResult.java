package com.ling.lingpicturebackend.model.file;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * AI识别图片结果
 */
@Data
public class AiRecognizePictureResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * AI生成的图片简介
     */
    private String introduction;

    /**
     * AI识别的标签列表
     */
    private List<String> tags;

    /**
     * AI识别的分类
     */
    private String category;

    /**
     * 置信度（0-1）
     */
    private Double confidence;
}
