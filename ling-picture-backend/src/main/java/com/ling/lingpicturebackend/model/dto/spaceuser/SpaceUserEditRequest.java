package com.ling.lingpicturebackend.model.dto.spaceuser;

import lombok.Data;

/**
 * 空间用户编辑请求
 */
@Data
public class SpaceUserEditRequest {

    /**
     * id
     */
    private Long id;

    /**
     * 空间角色：viewer/editor/admin
     */
    private String spaceRole;
}
