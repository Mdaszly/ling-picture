package com.ling.lingpicturebackend.controller;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ling.lingpicturebackend.annotation.AuthCheck;
import com.ling.lingpicturebackend.common.BaseResponse;
import com.ling.lingpicturebackend.common.DeleteRequest;
import com.ling.lingpicturebackend.common.ResultUtils;
import com.ling.lingpicturebackend.constant.UserConstant;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.manager.SpaceUserAuthManager;
import com.ling.lingpicturebackend.model.dto.space.SpaceAddRequest;
import com.ling.lingpicturebackend.model.dto.space.SpaceEditRequest;
import com.ling.lingpicturebackend.model.dto.space.SpaceQueryRequest;
import com.ling.lingpicturebackend.model.dto.space.SpaceUpdateRequest;
import com.ling.lingpicturebackend.model.entits.Space;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.enums.SpaceLevelEnum;
import com.ling.lingpicturebackend.model.vo.SpaceLevel;
import com.ling.lingpicturebackend.model.vo.SpaceVO;
import com.ling.lingpicturebackend.service.SpaceService;
import com.ling.lingpicturebackend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 空间管理控制器
 * 负责处理图片的上传、更新等业务请求
 */
@Slf4j
@RestController
@RequestMapping("/space")
@Tag(name = "空间管理", description = "空间创建、查询、编辑等接口")
public class SpaceController {

    @Resource
    private SpaceService spaceService;

    @Resource
    private UserService userService;

    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;


    @PostMapping
    @Operation(summary = "创建空间", description = "创建空间")
    public BaseResponse<Long> addSpace(@RequestBody SpaceAddRequest spaceAddRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceAddRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        long newId = spaceService.addSpace(spaceAddRequest, loginUser);
        return ResultUtils.success(newId);
    }

    /**
     * 获取所有空间级别列表
     * 用于前端创建空间时选择空间级别
     *
     * @return 空间级别列表
     */
    @GetMapping("/list/level")
    @Operation(summary = "获取所有空间级别", description = "返回所有空间级别配置信息，便于前端展示")
    public BaseResponse<List<SpaceLevel>> listSpaceLevel() {
        // 获取所有枚举并转换为 SpaceLevel 列表
        List<SpaceLevel> spaceLevelList = Arrays.stream(SpaceLevelEnum.values())
                .map(spaceLevelEnum -> new SpaceLevel(
                        spaceLevelEnum.getValue(),
                        spaceLevelEnum.getText(),
                        spaceLevelEnum.getMaxCount(),
                        spaceLevelEnum.getMaxSize()
                ))
                .collect(Collectors.toList());
        return ResultUtils.success(spaceLevelList);
    }


    @PostMapping("/delete")
    @Operation(summary = "删除空间", description = "删除空间")
    public BaseResponse<Boolean> deleteSpace(@RequestBody DeleteRequest deleteRequest,
                                             HttpServletRequest request) {
        // 1. 判断删除请求是否为空
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 2. 获取当前登录用户信息
        User loginUser = userService.getLoginUser(request);
        long id = deleteRequest.getId();
        // 3. 判断要删的空间是否存在
        Space oldSpace = spaceService.getById(id);
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR);
        // 4. 仅本人和管理员可以删除
        if (!oldSpace.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 5. 删除空间(操作数据库)
        boolean result = spaceService.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    /*
     * 更新空间(仅管理员可用)
     * */
    @PostMapping("/update")
//    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "更新空间", description = "更新空间元数据")
    public BaseResponse<Boolean> updateSpace(@RequestBody SpaceUpdateRequest spaceUpdateRequest, HttpServletRequest request) {
        // 1. 判断请求参数是否为空
        if (spaceUpdateRequest == null || spaceUpdateRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 2. 将实体类和DTO进行转换
        Space space = new Space();
        BeanUtil.copyProperties(spaceUpdateRequest, space);
        // 3. 补充参数
        spaceService.fillSpaceBySpaceLevel(space);
        // 4. 数据校验
        spaceService.validSpace(space, false);
        // 5. 判断是否存在
        long id = spaceUpdateRequest.getId();
        Space oldSpace = spaceService.getById(space.getId());
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR);

        // ✅ 在这里补充：获取当前登录用户
        User loginUser = userService.getLoginUser(request);

        // 6. 操作数据库
        boolean result = spaceService.updateById(space);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    /*
     * 根据id获取空间(仅管理)
     * */
    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE) // 限制仅管理员可查看原始数据
    @Operation(summary = "管理员查看空间详情", description = "查看空间完整信息，包含系统字段")
    public BaseResponse<Space> getSpaceById(long id, HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);

        // 2. 查询数据库
        Space space = spaceService.getById(id);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR);

        // 3. 返回原始对象
        return ResultUtils.success(space);
    }

    /**
     * 根据 ID 获取空间详情（封装类，普通用户可用）
     * 返回脱敏后的 VO 对象，并关联了上传者的用户信息
     *
     * @param id      空间 ID
     * @param request HTTP 请求对象
     * @return 封装后的空间视图对象
     */
    @GetMapping("/get/vo")
    @Operation(summary = "查看空间详情", description = "查看空间信息及上传者信息")
    public BaseResponse<SpaceVO> getSpaceVOById(long id, HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);

        // 2. 查询数据库获取原始数据
        Space space = spaceService.getById(id);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR);
        SpaceVO spaceVO = spaceService.getSpaceVO(space, request);
        User loginUser = userService.getLoginUser(request);
        log.info("空间详情查询：空间ID={}, 空间userId={}, 登录用户ID={}", id, space.getUserId(), loginUser.getId());
        List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
        log.info("空间详情查询：权限列表={}", permissionList);
        spaceVO.setPermissionList(permissionList);

        // 3. 获取封装类（Service 层会处理关联查询用户信息）
        return ResultUtils.success(spaceVO);
    }

    /**
     * 分页获取空间列表（原始数据，仅管理员可用）
     * 管理员后台管理使用，返回完整字段
     *
     * @param spaceQueryRequest 查询条件（包含分页参数）
     * @param request           HTTP 请求对象
     * @return 空间分页数据
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "管理员分页查询空间", description = "后台管理用，返回原始数据")
    public BaseResponse<Page<Space>> listSpaceByPage(@RequestBody SpaceQueryRequest spaceQueryRequest,
                                                     HttpServletRequest request) {
        long current = spaceQueryRequest.getCurrent();
        long size = spaceQueryRequest.getPageSize();

        // 查询数据库（使用 MyBatis-Plus 分页插件）
        Page<Space> spacePage = spaceService.page(new Page<>(current, size),
                spaceService.getQueryWrapper(spaceQueryRequest));
        return ResultUtils.success(spacePage);
    }

    /**
     * 分页获取空间列表（封装类，普通用户可用）
     * 前端页面展示使用，返回脱敏数据并关联用户信息
     *
     * @param spaceQueryRequest 查询条件
     * @param request           HTTP 请求对象
     * @return 空间分页数据（VO）
     */
    @PostMapping("/list/page/vo")
    @Operation(summary = "分页查询空间列表", description = "前端展示用，返回脱敏数据")
    public BaseResponse<Page<SpaceVO>> listSpaceVOByPage(@RequestBody SpaceQueryRequest spaceQueryRequest,
                                                         HttpServletRequest request) {
        long current = spaceQueryRequest.getCurrent();
        long size = spaceQueryRequest.getPageSize();

        // 限制爬虫：防止恶意用户一次性拉取过多数据，控制单次请求负载
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);


        // 查询数据库
        Page<Space> spacePage = spaceService.page(new Page<>(current, size),
                spaceService.getQueryWrapper(spaceQueryRequest));

        // 获取封装类（批量关联用户信息，优化性能）
        Page<SpaceVO> spaceVOPage = spaceService.getSpaceVOPage(spacePage, request);
        
        // 为每个空间设置权限列表
        User loginUser = userService.getLoginUser(request);
        spaceVOPage.getRecords().forEach(spaceVO -> {
            Space space = SpaceVO.voToObj(spaceVO);
            List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
            spaceVO.setPermissionList(permissionList);
//            log.info("空间列表权限：空间ID={}, 空间类型={}, 空间userId={}, 登录用户ID={}, 权限列表={}",
//                    spaceVO.getId(), spaceVO.getSpaceType(), spaceVO.getUserId(), loginUser.getId(), permissionList);
        });
        
        return ResultUtils.success(spaceVOPage);
    }


    /**
     * 编辑空间信息（普通用户可用）
     * 允许用户修改自己上传的空间简介、名称、标签等（不含文件本身）
     *
     * @param spaceEditRequest 编辑请求参数
     * @param request          HTTP 请求对象
     * @return 操作结果
     */
    @PostMapping("/edit")
    @Operation(summary = "编辑空间信息", description = "修改空间元数据")
    public BaseResponse<Boolean> editSpace(@RequestBody SpaceEditRequest spaceEditRequest,
                                           HttpServletRequest request) {
        // 1. 参数校验
        if (spaceEditRequest == null || spaceEditRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        // 2. 将 DTO 转换为 Entity
        // 使用 Hutool 的工具类进行属性复制
        Space space = new Space();
        BeanUtil.copyProperties(spaceEditRequest, space);

        // 设置编辑时间
        space.setEditTime(new Date());

        // 2. 补充空间限额数据
        spaceService.fillSpaceBySpaceLevel(space);
        // 3. 数据校验
        spaceService.validSpace(space, false);

        // 4. 权限校验（防止越权修改）
        User loginUser = userService.getLoginUser(request);
        long id = spaceEditRequest.getId();
        Space oldSpace = spaceService.getById(id);
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR);

        // 仅本人或管理员可编辑
        if (!oldSpace.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }

        // 5. 操作数据库
        boolean result = spaceService.updateById(space);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);

        return ResultUtils.success(true);
    }


}
