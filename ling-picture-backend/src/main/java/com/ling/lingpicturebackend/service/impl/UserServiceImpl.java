package com.ling.lingpicturebackend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.model.auth.StpKit;
import com.ling.lingpicturebackend.model.dto.user.UserQueryRequest;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.enums.UserRoleEnum;
import com.ling.lingpicturebackend.model.vo.UserLoginVO;
import com.ling.lingpicturebackend.model.vo.UserVO;
import com.ling.lingpicturebackend.service.UserService;
import com.ling.lingpicturebackend.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.util.ArrayList;
import java.util.List;

import com.ling.lingpicturebackend.constant.UserConstant;

import static com.ling.lingpicturebackend.constant.UserConstant.USER_LOGIN_STATE;

/**
 * @author a1620
 * @description 针对表【user(用户)】的数据库操作Service实现
 * @createDate 2026-04-01 18:07:33
 */
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserService {
    @Override
    public boolean isAdmin(User user) {
        return user != null && UserRoleEnum.ADMIN.getValue().equals(user.getUserRole());
    }


    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        // 1. 校验参数
        if (StrUtil.hasBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号过短");
        }
        if (userPassword.length() < 8 || checkPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
        }
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }
        // 2. 检查用户账号是否和数据库中已有的重复
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        long count = this.count(queryWrapper);
        if (count > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复");
        }
        // 3. 密码一定要加密
        String encryptPassword = getEncryptPassword(userPassword);
        // 4. 插入数据
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptPassword);
        user.setUserName("无名");
        user.setUserRole(UserRoleEnum.USER.getValue());
        boolean saveResult = this.save(user);
        if (!saveResult) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "注册失败");
        }
        return user.getId();
    }

    // 加密方法
    @Override
    public String getEncryptPassword(String userPassword) {
        return DigestUtils.md5DigestAsHex((UserConstant.PASSWORD_SALT + userPassword).getBytes());
    }

    /*
     * @param: userAccount, userPassword, request
     * @return: UserLoginVO
     * 返回脱敏后登录用户信息
     * */
    @Override
    public UserLoginVO userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        // 1. 校验参数
        if (StrUtil.hasBlank(userAccount, userPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户输入账号过短");
        }
        if (userPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户输入密码过短");
        }
        // 2. 对用户传递的密码进行加密
        String encryptPassword = getEncryptPassword(userPassword);
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        queryWrapper.eq("userPassword", encryptPassword);
        User user = this.baseMapper.selectOne(queryWrapper);
        // 3. 查询用户是否存在
        if (user == null) {
            log.info("user login failed, userAccount cannot match Password");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在或密码错误");
        }
        // 4. 保存用户的登录态
        request.getSession().setAttribute(USER_LOGIN_STATE, user);
        // 5. 记录用户登录态到 Sa-Token 中，便于空间鉴权中使用，注意保证该用户信息与 SpringSession中的信息过期时间一致
        StpKit.SPACE.login(user.getId());
        StpKit.SPACE.getSession().set(USER_LOGIN_STATE, user);
        return this.getLoginUserVO(user);
    }

    /*
     * @param: user
     * @return: UserLoginVO
     *
     * */
    @Override
    public UserLoginVO getLoginUserVO(User user) {
        if (user == null) {
            return null;
        }
        // 用户脱敏(借用hutool工具类，将原始用户数据的全部数据放入脱敏后的)
        UserLoginVO userLoginVO = new UserLoginVO();
        BeanUtil.copyProperties(user, userLoginVO);
        return userLoginVO;
    }

    @Override
    public User getLoginUser(HttpServletRequest request) {
        // 1. 从session中获取当前登录用户
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        User currentUser = (User) userObj;
        if (currentUser == null || currentUser.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        // 2. 从数据库中该用户是否存在
        // 为什么要再次查询数据库？
        // 1. Session 可能过期，但用户数据还在（比如被管理员删除了）
        // 2. 确保拿到的是数据库中的最新数据（用户信息可能已更新）
        // 3. 防止 Session 数据被篡改
        long userId = currentUser.getId();
        currentUser = this.getById(userId);
        // 如果数据库中查不到该用户（可能已被删除）
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        return currentUser;
    }

    @Override
    public boolean userLogout(HttpServletRequest request) {
        // 1.判断用户是否登录
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        if (userObj == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        // 2. 移除登录态
        request.getSession().removeAttribute(USER_LOGIN_STATE);
        return true;
    }

    /*
     * 获取脱敏后的用户 信息
     * @param: user
     * @return: UserLoginVO
     * */
    @Override
    public UserVO getUserVO(User user) {
        // 1. 获取原始用户信息
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        // 2. 脱敏
        BeanUtil.copyProperties(user, userVO);
        return userVO;
    }

    /*
     * 获取脱敏后的用户列表
     * @param: userList
     * @return: List<UserLoginVO>
     * */
    @Override
    public List<UserVO> listUserVO(List<User> userList) {
        // 1. 获取原始用户信息
        if (CollUtil.isEmpty(userList)) {
            return new ArrayList<>();
        }
        // 2. 对列表的每个用户信息进行脱敏
        return userList.stream().map(this::getUserVO).toList();
    }

    /*
     * 获取查询条件
     * @param: userQueryRequest
     * @return: QueryWrapper<User>
     * */
    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        // ========== 参数校验 ==========
        if (userQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }

        // ========== 第一步：从请求对象中提取查询条件 ==========
        Long id = userQueryRequest.getId();
        String userAccount = userQueryRequest.getUserAccount();
        String userName = userQueryRequest.getUserName();
        String userProfile = userQueryRequest.getUserProfile();
        String userRole = userQueryRequest.getUserRole();

        // 从父类 PageRequset 继承的分页和排序参数
        String sortField = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();

        // ========== 第二步：创建 QueryWrapper 对象 ==========
        // QueryWrapper 是 MyBatis-Plus 提供的查询条件构造器
        // 作用：通过 Java 代码动态构建 SQL 查询条件
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();

        // ========== 第三步：动态添加查询条件 ==========

        // 1. 精确匹配 id（如果 id 不为空）
        // 对应 SQL: WHERE id = ?
        // ObjUtil.isNotNull(id) 是条件判断，只有 id 不为空时才添加这个条件
        queryWrapper.eq(ObjUtil.isNotNull(id), "id", id);

        // 2. 精确匹配用户角色
        // 对应 SQL: AND userRole = ?
        queryWrapper.eq(ObjUtil.isNotNull(userRole), "userRole", userRole);

        // 3. 模糊匹配用户账号（如果账号不为空）
        // 对应 SQL: AND userAccount LIKE '%?%'
        // 例如：userAccount = "zhang" → LIKE '%zhang%'
        queryWrapper.like(StrUtil.isNotBlank(userAccount), "userAccount", userAccount);

        // 4. 模糊匹配用户昵称
        // 对应 SQL: AND userName LIKE '%?%'
        queryWrapper.like(StrUtil.isNotBlank(userName), "userName", userName);

        // 5. 模糊匹配用户简介
        // 对应 SQL: AND userProfile LIKE '%?%'
        queryWrapper.like(StrUtil.isNotBlank(userProfile), "userProfile", userProfile);

        // ========== 第四步：添加排序条件 ==========
        // orderBy 方法参数说明：
        // - 第一个参数：是否添加排序条件（只有 sortField 不为空时才排序）
        // - 第二个参数：是否升序（true=升序，false=降序）
        // - 第三个参数：排序字段
        // 对应 SQL: ORDER BY sortField ASC/DESC
        queryWrapper.orderBy(
                StrUtil.isNotEmpty(sortField),
                sortOrder.equals("ascend"),
                sortField
        );

        // ========== 第五步：返回 QueryWrapper ==========
        return queryWrapper;
    }


}




