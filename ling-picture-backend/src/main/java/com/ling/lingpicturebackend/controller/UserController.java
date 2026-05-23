package com.ling.lingpicturebackend.controller;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ling.lingpicturebackend.annotation.AuthCheck;
import com.ling.lingpicturebackend.common.BaseResponse;
import com.ling.lingpicturebackend.common.DeleteRequest;
import com.ling.lingpicturebackend.common.ResultUtils;
import com.ling.lingpicturebackend.constant.UserConstant;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.model.dto.user.*;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.vo.UserLoginVO;
import com.ling.lingpicturebackend.model.vo.UserVO;
import com.ling.lingpicturebackend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
// 关键：删除 /api 前缀，因为全局已配置 context-path=/api
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;

    /*
     * 用户注册
     * */
    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "注册新用户账号")
    public BaseResponse<Long> userRegister(@RequestBody UserRegisterRequest userRegisterRequest) {
        ThrowUtils.throwIf(userRegisterRequest == null, ErrorCode.PARAMS_ERROR);
        String userAccount = userRegisterRequest.getUserAccount();
        String userPassword = userRegisterRequest.getUserPassword();
        String checkPassword = userRegisterRequest.getCheckPassword();
        long result = userService.userRegister(userAccount, userPassword, checkPassword);
        return ResultUtils.success(result);
    }

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "用户账号密码登录")
    public BaseResponse<UserLoginVO> userLogin(@RequestBody UserLoginRequest userLoginRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(userLoginRequest == null, ErrorCode.PARAMS_ERROR);
        String userAccount = userLoginRequest.getUserAccount();
        String userPassword = userLoginRequest.getUserPassword();

        UserLoginVO UserLoginVO = userService.userLogin(userAccount, userPassword, request);
        return ResultUtils.success(UserLoginVO);
    }

    /*
     * 获取当前登录用户
     * */
    @GetMapping("/get/login")
    @Operation(summary = "获取当前登录用户", description = "获取当前已登录用户的脱敏信息")
    public BaseResponse<UserLoginVO> getLoginUser(HttpServletRequest request) {
        // 1. 从session中获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        // 2. 给前端返回脱敏后的用户信息
        return ResultUtils.success(userService.getLoginUserVO(loginUser));
    }

    /*
     * 用户注销
     */
    @PostMapping("/logout")
    @Operation(summary = "退出登录", description = "注销当前用户登录状态")
    public BaseResponse<Boolean> userLogout(HttpServletRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        // 1. 调用Service层，实现用户注销
        boolean result = userService.userLogout(request);
        return ResultUtils.success(result);
    }

    /*
     * 创建用户
     *
     * */
    @PostMapping("/add")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "创建用户", description = "管理员后台创建新用户")
    public BaseResponse<Long> addUser(@RequestBody UserAddRequest userAddRequest, HttpServletRequest request) {
        // 1. 判断增加的参数是否为空
        ThrowUtils.throwIf(userAddRequest == null, ErrorCode.PARAMS_ERROR);
        // 2. 拷贝源数据到目标对象(前端请求参数交给数据库)
        User user = new User();
        BeanUtil.copyProperties(userAddRequest, user);
        // 设置初始密码
        final String DEFAULT_PASSWORD = "12345678";
        String encryptPassword = DigestUtils.md5DigestAsHex((DEFAULT_PASSWORD).getBytes());
        user.setUserPassword(encryptPassword);
        // 3. 添加用户
        boolean result = userService.save(user);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(user.getId());

    }

    /*
     * 根据ID查询用户
     *
     *
     * */
    @PostMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "管理员查询用户", description = "根据 ID 获取用户原始信息（含密码等）")
    public BaseResponse<User> getUserById(Long id) {
        // 2. 判断参数是否为空
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        // 3. 根据id查询用户
        User user = userService.getById(id);
        // 4. 判断用户是否存在
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR);
        // 5. 返回用户
        return ResultUtils.success(user);
    }

    /*
     * 根据id获取包装类(脱敏后的信息)
     * 用户也可以操作
     * */
    @PostMapping("/get/vo")
    @Operation(summary = "查询用户详情", description = "根据 ID 获取用户脱敏信息")
    public BaseResponse<UserVO> getUserVOById(Long id) {
        // 1. 先调用上面的接口获取原始数据
        BaseResponse<User> response = getUserById(id);

        // 2. 从响应中提取 User 对象
        User user = response.getData();

        // 3. 转换为 UserVO（脱敏）
        UserVO userVO = userService.getUserVO(user);

        // ✅ 返回脱敏后的数据
        return ResultUtils.success(userVO);
    }

    /*
     * 删除用户
     *
     * */
    @PostMapping("/delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "删除用户", description = "管理员删除指定用户")
    public BaseResponse<Boolean> deleteUser(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        // 1. 获取参数
        ThrowUtils.throwIf(deleteRequest == null || deleteRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);
        // 2. 删除用户
        boolean result = userService.removeById(deleteRequest.getId());
        return ResultUtils.success(result);
    }

    /*
     * 更新用户
     *
     * */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "更新用户", description = "管理员更新用户信息")
    public BaseResponse<Boolean> updateUser(@RequestBody UserUpdateRequest userUpdateRequest, HttpServletRequest request) {
        // 1. 判断是否为空
        ThrowUtils.throwIf(userUpdateRequest == null || userUpdateRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);
        // 2. 更新用户
        // 2.1 拷贝源数据到目标对象
        User user = new User();
        BeanUtil.copyProperties(userUpdateRequest, user);
        // 2.2 更新 用户
        boolean result = userService.updateById(user);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(result);

    }


    /*
     * 分页获取用户封装列表 (分页查询)
     * 管理员
     * */
    @PostMapping("/list/page/vo")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "分页查询用户", description = "管理员分页获取用户列表")
    public BaseResponse<Page<UserVO>> listUserVOByPage(@RequestBody UserQueryRequest userQueryRequest, HttpServletRequest request) {
        // ========== 第一步：参数校验 ==========
        // 检查请求对象是否为空
        ThrowUtils.throwIf(userQueryRequest == null, ErrorCode.PARAMS_ERROR);

        // ========== 第二步：提取分页参数 ==========
        // 从请求对象中获取当前页号（第几页）
        long current = userQueryRequest.getCurrent();

        // 从请求对象中获取页面大小（每页多少条数据）
        long pageSize = userQueryRequest.getPageSize();

        // ========== 第三步：执行分页查询 ==========
        // 创建分页对象：指定当前页和页面大小
        // Page<> 是 MyBatis-Plus 提供的分页对象
        Page<User> userPage = userService.page(
                new Page<>(current, pageSize),  // 分页参数
                userService.getQueryWrapper(userQueryRequest)  // 查询条件
        );

        // ========== 第四步：转换为脱敏数据 ==========
        // 创建新的分页对象用于存放脱敏后的 UserVO 数据
        // 参数说明：current=当前页，pageSize=页面大小，total=总记录数
        Page<UserVO> userVOPage = new Page<>(current, pageSize, userPage.getTotal());

        // 获取原始用户列表（从分页对象中提取）
        List<User> userList = userPage.getRecords();

        // 将 User 列表转换为 UserVO 列表（脱敏处理）
        List<UserVO> userVOList = userService.listUserVO(userList);

        // 将脱敏后的列表设置到分页对象中
        userVOPage.setRecords(userVOList);

        // ========== 第五步：返回结果 ==========
        return ResultUtils.success(userVOPage);
    }

    /*
     * 更新当前登录用户个人信息
     * */
    @PostMapping("/update/profile")
    @Operation(summary = "更新个人信息", description = "更新当前登录用户的个人信息")
    public BaseResponse<UserVO> updateUserProfile(@RequestBody UserUpdateRequest userUpdateRequest, HttpServletRequest request) {
        // 1. 校验参数
        ThrowUtils.throwIf(userUpdateRequest == null, ErrorCode.PARAMS_ERROR);

        // 2. 获取当前登录用户
        User loginUser = userService.getLoginUser(request);

        // 3. 构建更新对象
        User user = new User();
        user.setId(loginUser.getId());
        user.setUserName(userUpdateRequest.getUserName());
        user.setUserAvatar(userUpdateRequest.getUserAvatar());
        user.setUserProfile(userUpdateRequest.getUserProfile());

        // 4. 更新用户信息
        boolean result = userService.updateById(user);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);

        // 5. 获取更新后的用户信息
        User updatedUser = userService.getById(loginUser.getId());

        // 6. 返回脱敏后的用户信息
        return ResultUtils.success(userService.getUserVO(updatedUser));
    }


}










