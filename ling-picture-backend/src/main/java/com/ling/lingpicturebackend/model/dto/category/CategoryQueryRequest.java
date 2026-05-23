package com.ling.lingpicturebackend.model.dto.category;

import com.ling.lingpicturebackend.common.PageRequset;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 分类查询请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CategoryQueryRequest extends PageRequset implements Serializable {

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
     * 创建用户 id
     */
    private Long userId;
}
