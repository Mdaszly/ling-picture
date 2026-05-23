package com.ling.lingpicturebackend.model.dto.user;

import com.ling.lingpicturebackend.common.PageRequset;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 用户查询请求参数
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserQueryRequest extends PageRequset implements Serializable {

    private static final long serialVersionUID = 3191241716373120793L;

    /**
     * 用户 id
     */
    private Long id;

    /**
     * 用户账号
     */
    private String userAccount;

    /**
     * 用户昵称
     */
    private String userName;

    /**
     * 用户简介
     */
    private String userProfile;

    /**
     * 用户角色：user/admin
     */
    private String userRole;
}
