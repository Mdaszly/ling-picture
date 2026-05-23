package com.ling.lingpicturebackend.model.dto.tag;

import lombok.Data;

import java.io.Serializable;

/**
 * 标签创建请求
 */
@Data
public class TagAddRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 标签名称
     */
    private String name;

    /**
     * 标签分类（可选）
     */
    private String category;
}
