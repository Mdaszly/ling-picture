package com.ling.lingpicturebackend.model.dto.tag;

import lombok.Data;

import java.io.Serializable;

/**
 * 标签更新请求
 */
@Data
public class TagUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    private Long id;

    /**
     * 标签名称
     */
    private String name;

    /**
     * 标签分类（可选）
     */
    private String category;
}
