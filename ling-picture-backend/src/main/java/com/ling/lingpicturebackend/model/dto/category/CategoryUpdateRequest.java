package com.ling.lingpicturebackend.model.dto.category;

import lombok.Data;

import java.io.Serializable;

/**
 * 分类更新请求
 */
@Data
public class CategoryUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    private Long id;

    /**
     * 分类名称
     */
    private String name;

    /**
     * 分类描述
     */
    private String description;
}
