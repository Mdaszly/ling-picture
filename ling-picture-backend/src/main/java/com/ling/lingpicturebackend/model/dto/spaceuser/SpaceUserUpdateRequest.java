package com.ling.lingpicturebackend.model.dto.spaceuser;

import lombok.Data;

/**
 * 空间用户更新请求
 */
@Data
public class SpaceUserUpdateRequest {

    /**
     * id
     */
    private Long id;

    /**
     * 空间角色：viewer/editor/admin
     */
    private String spaceRole;
}
