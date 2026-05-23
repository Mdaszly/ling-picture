package com.ling.lingpicturebackend.model.dto.spaceuser;

import lombok.Data;

/**
 * 空间用户添加请求
 */
@Data
public class SpaceUserAddRequest {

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
}
