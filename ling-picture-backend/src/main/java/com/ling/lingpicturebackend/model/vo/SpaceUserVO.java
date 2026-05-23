package com.ling.lingpicturebackend.model.vo;

import cn.hutool.core.bean.BeanUtil;
import com.ling.lingpicturebackend.model.entits.Space;
import com.ling.lingpicturebackend.model.entits.SpaceUser;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 空间用户 VO
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SpaceUserVO implements Serializable {

    /**
     * id
     */
    private Long id;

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
     * 空间角色文本
     */
    private String spaceRoleText;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 用户信息
     */
    private UserVO user;

    /**
     * 空间信息
     */
    private SpaceVO space;

    private static final long serialVersionUID = 1L;

    /**
     * 封装类转对象
     *
     * @param spaceUserVO 空间用户VO
     * @return 空间用户对象
     */
    public static Space voToObj(SpaceUserVO spaceUserVO) {
        if (spaceUserVO == null) {
            return null;
        }
        Space space = new Space();
        BeanUtil.copyProperties(spaceUserVO, space);
        return space;
    }

    /**
     * 对象转封装类
     *
     * @param spaceUser 空间对象
     * @return 空间VO
     */
    public static SpaceUserVO objToVo(SpaceUser spaceUser) {
        if (spaceUser == null) {
            return null;
        }
        SpaceUserVO spaceUserVO = new SpaceUserVO();
        BeanUtil.copyProperties(spaceUser, spaceUserVO);
        return spaceUserVO;
    }
}
