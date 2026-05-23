package com.ling.lingpicturebackend.constant;

/*
 * 用户常量
 *
 * */
public interface UserConstant {

    //  region 权限

    /*
     * 用户登录态键
     * */
    String USER_LOGIN_STATE = "user_login";

    /*
     * 默认权限
     * */
    String DEFAULT_ROLE = "user";

    /*
     * 管理员权限
     * */
    String ADMIN_ROLE = "admin";

    /**
     * 密码加密盐（勿提交弱盐到公开仓库；生产环境建议放环境变量）
     */
    String PASSWORD_SALT = "ling-picture";

    //  endregion

}
