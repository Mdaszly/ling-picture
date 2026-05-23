package com.ling.lingpicturebackend.model.dto.tag;

import com.ling.lingpicturebackend.common.PageRequset;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 标签查询请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TagQueryRequest extends PageRequset implements Serializable {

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
     * 标签分类
     */
    private String category;

    /**
     * 创建用户 id
     */
    private Long userId;
}
