package com.ling.lingpicturebackend.model.dto.category;

import lombok.Data;

import java.io.Serializable;

/**
 * 分类创建请求
 */
@Data
public class CategoryAddRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 分类名称
     */
    private String name;

    /**
     * 分类描述
     */
    private String description;
}
