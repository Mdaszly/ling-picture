package com.ling.lingpicturebackend.model.dto.spaceuser;

import lombok.Data;

/**
 * 空间用户查询请求
 */
@Data
public class SpaceUserQueryRequest {

    /**
     * 空间 id
     */
    private Long spaceId;

    /**
     * 用户 id
     */
    private Long userId;

    /**
     * 空间角色：viewer/editor/admin
     */
    private String spaceRole;

    /**
     * 分页大小
     */
    private Integer pageSize;

    /**
     * 分页页码
     */
    private Integer pageNum;
}
