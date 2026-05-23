package com.ling.lingpicturebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ling.lingpicturebackend.model.dto.user.UserQueryRequest;
import com.ling.lingpicturebackend.model.entits.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ling.lingpicturebackend.model.vo.UserLoginVO;
import com.ling.lingpicturebackend.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 * @author a1620
 * @description 针对表【user(用户)】的数据库操作Service
 * @createDate 2026-04-01 18:07:33
 */
public interface UserService extends IService<User> {
    /*
     * 用户注册
     * @param userAccount 用户账户
     * @param userPassword 用户密码
     * @param checkPassword 校验密码
     *
     * */

    long userRegister(String userAccount, String userPassword, String checkPassword);

    // 获取加密后的密码
    String getEncryptPassword(String userPassword);

    /*
     * 用户登录
     * @param userAccount 用户账户
     * @param userPassword 用户密码
     *
     * */
    UserLoginVO userLogin(String userAccount, String userPassword, HttpServletRequest request);

    /*
     * 获取脱敏登录用户信息
     *
     * */
    UserLoginVO getLoginUserVO(User user);

    /*
     * 获取当前登录用户信息
     * */
    User getLoginUser(HttpServletRequest request);

    /*
     * 用户注销(注销登录态)
     * @param request
     * @return User
     */
    public boolean userLogout(HttpServletRequest request);

    /*
     * 获取脱敏用户信息(单个)
     *  @param user
     * @return User
     * */
    UserVO getUserVO(User user);

    /*
     * 获取脱敏用户信息(列表)
     * @param userList
     * @return List<User>
     * */

    List<UserVO> listUserVO(List<User> userList);

    /*
     * 判断用户是否为管理员(后续要用)
     * @param user  用户
     * @return  是否为管理员
     * */
    boolean isAdmin(User user);
    /*
     * 将查询请求转为QueryWrapper对象
     * @param userQueryRequest  查询条件
     * */

    QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);
}
