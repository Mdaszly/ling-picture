package com.ling.lingpicturebackend.controller;

import com.ling.lingpicturebackend.model.auth.annotation.SaCheckPermission;
import cn.hutool.core.util.ObjUtil;
import com.ling.lingpicturebackend.common.DeleteRequest;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.model.auth.SpaceUserPermissionConstant;
import com.ling.lingpicturebackend.model.dto.spaceuser.SpaceUserAddRequest;
import com.ling.lingpicturebackend.model.dto.spaceuser.SpaceUserEditRequest;
import com.ling.lingpicturebackend.model.dto.spaceuser.SpaceUserQueryRequest;
import com.ling.lingpicturebackend.model.entits.Space;
import com.ling.lingpicturebackend.model.entits.SpaceUser;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.enums.SpaceRoleEnum;
import com.ling.lingpicturebackend.model.enums.SpaceTypeEnum;
import com.ling.lingpicturebackend.model.vo.SpaceUserVO;
import com.ling.lingpicturebackend.service.SpaceService;
import com.ling.lingpicturebackend.service.SpaceUserService;
import com.ling.lingpicturebackend.common.BaseResponse;

import com.ling.lingpicturebackend.common.ResultUtils;
import com.ling.lingpicturebackend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 * 空间用户控制器
 */
@RestController
@RequestMapping("/spaceUser")
public class SpaceUserController {

    @Resource
    private SpaceUserService spaceUserService;
    @Resource
    private UserService userService;
    @Resource
    @Lazy
    private SpaceService spaceService;
    /**
     * 添加空间成员
     * @param spaceUserAddRequest 添加请求
     * @param request request
     * @return id
     */
    @PostMapping("/add")
    @Operation(summary = "添加空间成员",description = "添加空间成员到团队空间")
    @SaCheckPermission(value = SpaceUserPermissionConstant.SPACE_USER_MANAGE)
    public BaseResponse<Long> addSpaceUser(@RequestBody SpaceUserAddRequest spaceUserAddRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceUserAddRequest == null, ErrorCode.PARAMS_ERROR);
        long id = spaceUserService.addSpaceUser(spaceUserAddRequest);
        return ResultUtils.success(id);
    }

    /**
     * 编辑成员信息（设置权限）
     * @param spaceUserEditRequest 编辑请求
     * @param request request
     * @return 是否成功
     */
    @PostMapping("/edit")
    @Operation(summary = "编辑空间成员",description = "设置空间成员权限")
    @SaCheckPermission(value = SpaceUserPermissionConstant.SPACE_USER_MANAGE)
    public BaseResponse<Boolean> editSpaceUser(@RequestBody SpaceUserEditRequest spaceUserEditRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(spaceUserEditRequest == null || spaceUserEditRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);
        // 将实体类和 DTO 进行转换
        SpaceUser spaceUser = new SpaceUser();
        BeanUtils.copyProperties(spaceUserEditRequest, spaceUser);

        // 判断是否存在
        long id = spaceUserEditRequest.getId();
        SpaceUser oldSpaceUser = spaceUserService.getById(id);
        ThrowUtils.throwIf(oldSpaceUser == null, ErrorCode.NOT_FOUND_ERROR);
        String oldRole = oldSpaceUser.getSpaceRole();
        String newRole = spaceUser.getSpaceRole();

        if (newRole != null && !newRole.equals(oldRole)) {
            Space space = spaceService.getById(oldSpaceUser.getSpaceId());
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");

            if (space.getSpaceType() == 1) {
                if (SpaceRoleEnum.ADMIN.getValue().equals(oldRole) && !SpaceRoleEnum.ADMIN.getValue().equals(newRole)) {
                    long adminCount = spaceUserService.lambdaQuery()
                            .eq(SpaceUser::getSpaceId, oldSpaceUser.getSpaceId())
                            .eq(SpaceUser::getSpaceRole, SpaceRoleEnum.ADMIN.getValue())
                            .count();

                    ThrowUtils.throwIf(adminCount <= 1, ErrorCode.OPERATION_ERROR,
                            "团队空间必须至少有一个管理员，请先添加其他管理员或移交管理员权限");
                }
            }
        }
            // 数据校验
            spaceUserService.validSpaceUser(spaceUser, false);
            // 操作数据库
            boolean result = spaceUserService.updateById(spaceUser);
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
            return ResultUtils.success(true);
        }



    /**
     * 删除空间成员
     * @param deleteRequest
     * @param request request
     * @return 是否成功
     */
    @PostMapping("/delete")
    @Operation(summary = "删除空间成员",description = "删除空间成员")
    @SaCheckPermission(value = SpaceUserPermissionConstant.SPACE_USER_MANAGE)
    public BaseResponse<Boolean> deleteSpaceUser(@RequestParam DeleteRequest deleteRequest, HttpServletRequest request) {
        if(deleteRequest == null || deleteRequest.getId() <= 0){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long id = deleteRequest.getId();
        // 判断是否存在
        SpaceUser oldSpaceUser = spaceUserService.getById(id);
        ThrowUtils.throwIf(oldSpaceUser == null, ErrorCode.NOT_FOUND_ERROR);
        // 操作数据库
        boolean result = spaceUserService.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(result);
    }

    /**
     * 获取空间成员
     * @param spaceUserQueryRequest 查询请求
     * @return 空间用户VO
     */
    @GetMapping("/get")
    @Operation(summary = "获取空间成员",description = "获取空间成员")
    @SaCheckPermission(value = SpaceUserPermissionConstant.SPACE_USER_MANAGE)
    public BaseResponse<SpaceUser> getSpaceUser(@RequestParam SpaceUserQueryRequest spaceUserQueryRequest) {
        ThrowUtils.throwIf(spaceUserQueryRequest == null, ErrorCode.PARAMS_ERROR);
        Long spaceId = spaceUserQueryRequest.getSpaceId();
        Long userId = spaceUserQueryRequest.getUserId();
        ThrowUtils.throwIf(ObjUtil.hasEmpty(spaceId, userId), ErrorCode.PARAMS_ERROR);
        // 查询数据库
        SpaceUser spaceUser = spaceUserService.getOne(spaceUserService.getQueryWrapper(spaceUserQueryRequest));
        ThrowUtils.throwIf(spaceUser == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(spaceUser);
    }

    /**
     * 获取空间成员信息列表
     * @param spaceUserQueryRequest 查询请求
     * @param request request
     * @return 分页列表
     */
    @PostMapping("/list")
    @Operation(summary = "获取空间成员信息列表",description = "获取空间成员信息列表")
    @SaCheckPermission(value = SpaceUserPermissionConstant.SPACE_USER_MANAGE)
    public BaseResponse<List<SpaceUserVO>> listSpaceUser(@RequestBody(required = false) SpaceUserQueryRequest spaceUserQueryRequest, HttpServletRequest request) {
        List<SpaceUser> spaceUserList = spaceUserService.list(spaceUserService.getQueryWrapper(spaceUserQueryRequest));
        List<SpaceUserVO> spaceUserVOList = spaceUserService.getSpaceUserVOList(spaceUserList);
        return ResultUtils.success(spaceUserVOList);
    }

    /**
     * 查询我加入的团队空间列表
     * @param request request
     * @return 空间用户VO列表
     */
    @PostMapping("/list/my")
    public BaseResponse<List<SpaceUserVO>> listMyTeamSpace(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        SpaceUserQueryRequest spaceUserQueryRequest = new SpaceUserQueryRequest();
        spaceUserQueryRequest.setUserId(loginUser.getId());
        List<SpaceUser> spaceUserList = spaceUserService.list(
                spaceUserService.getQueryWrapper(spaceUserQueryRequest)
        );
        List<SpaceUserVO> spaceUserVOList = spaceUserService.getSpaceUserVOList(spaceUserList);
        // 仅返回团队空间（私有空间无 space_user 记录）
        List<SpaceUserVO> teamList = spaceUserVOList.stream()
                .filter(vo -> vo.getSpace() != null
                        && SpaceTypeEnum.TEAM.getValue() == vo.getSpace().getSpaceType())
                .collect(java.util.stream.Collectors.toList());
        return ResultUtils.success(teamList);
    }
}

