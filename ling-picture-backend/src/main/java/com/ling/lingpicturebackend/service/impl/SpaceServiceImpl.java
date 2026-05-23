package com.ling.lingpicturebackend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.model.dto.space.SpaceAddRequest;
import com.ling.lingpicturebackend.model.dto.space.SpaceQueryRequest;
import com.ling.lingpicturebackend.model.entits.Space;
import com.ling.lingpicturebackend.model.entits.SpaceUser;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.enums.SpaceLevelEnum;
import com.ling.lingpicturebackend.model.enums.SpaceRoleEnum;
import com.ling.lingpicturebackend.model.enums.SpaceTypeEnum;
import com.ling.lingpicturebackend.model.vo.SpaceVO;
import com.ling.lingpicturebackend.model.vo.UserVO;
import com.ling.lingpicturebackend.service.SpaceService;
import com.ling.lingpicturebackend.mapper.SpaceMapper;
import com.ling.lingpicturebackend.service.SpaceUserService;
import com.ling.lingpicturebackend.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author a1620
 * @description 针对表【space(空间)】的数据库操作Service实现
 * @createDate 2026-04-13 13:16:04
 */
@Service
public class SpaceServiceImpl extends ServiceImpl<SpaceMapper, Space>
        implements SpaceService {

    @Resource
    private UserService userService;

    @Resource
    private TransactionTemplate transactionTemplate;

    @Resource
    private SpaceUserService spaceUserService;

//    @Resource
//    @Lazy
//    private DynamicShardingManager dynamicShardingManager;


    public long addSpace(SpaceAddRequest spaceAddRequest, User loginUser) {
        // 1. 在此进行实体类和DTO的转换
        Space space = new Space();
        BeanUtil.copyProperties(spaceAddRequest, space);
        // 2.如果为空设置默认值
        if (StrUtil.isBlank(spaceAddRequest.getSpaceName())) {
            space.setSpaceName("默认空间");
        }
        if (spaceAddRequest.getSpaceLevel() == null) {
            space.setSpaceLevel(SpaceLevelEnum.COMMON.getValue());
        }
        if (space.getSpaceType() == null) {
            space.setSpaceType(SpaceTypeEnum.PRIVATE.getValue());
        }
        // 3. 填充数据
        this.fillSpaceBySpaceLevel(space);
        // 4. 数据校验
        this.validSpace(space, true);
        Long userId = loginUser.getId();
        space.setUserId(userId);
        // 5. 权限校验(普通用户只能创建普通空间)
        if (SpaceLevelEnum.COMMON.getValue() != spaceAddRequest.getSpaceLevel() &&
                !userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限创建指定级别的空间");
        }

        // 6. 针对用户进行加锁
        String lock = String.valueOf(userId).intern();
        synchronized (lock) {
            Long newSpaceId = transactionTemplate.execute(status -> {
                // 检查是否已有空间
                boolean exists = this.lambdaQuery()
                        .eq(Space::getUserId, userId)
                        .eq(Space::getSpaceType, space.getSpaceType())
                        .exists();
                ThrowUtils.throwIf(exists, ErrorCode.OPERATION_ERROR, "每个用户每类空间仅能创建一个");

                // 写入数据库
                boolean result = this.save(space);
                ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);

                // 如果是团队空间，关联新增团队成员记录
                if (SpaceTypeEnum.TEAM.getValue() == space.getSpaceType()) {
                    SpaceUser spaceUser = new SpaceUser();
                    spaceUser.setSpaceId(space.getId());
                    spaceUser.setUserId(userId);
                    spaceUser.setSpaceRole(SpaceRoleEnum.ADMIN.getValue());
                    result = spaceUserService.save(spaceUser);
                    ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR,"创建团队成员记录失败");
                }
                // 分表设计说明：
                // 虽然 ShardingSphere 已配置 picture 表按 spaceId 分表，但经评估：
                // 1. 图片库单表百万级数据时，合理索引+缓存即可满足性能需求
                // 2. 分表后跨空间查询（审核/统计）需 UNION 多表，反而降低性能
                // 3. 增加 CRUD 复杂度（每个操作必须带 spaceId 路由条件）
                //  保留分表代码供学习参考
                // dynamicShardingManager.createSpacePictureTable(space);

                // 返回新写入的数据 id
                return space.getId();
            });

            // 返回结果是包装类，可以做一些处理
            return Optional.ofNullable(newSpaceId).orElse(-1L);
        }
    }


    @Override
    public void validSpace(Space space, boolean add) {
        // 1. 空值校验
        ThrowUtils.throwIf(space == null, ErrorCode.PARAMS_ERROR);
        // 2. 从对象中取值
        Long id = space.getId();
        String spaceName = space.getSpaceName();
        Integer spaceLevel = space.getSpaceLevel();
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(spaceLevel);
        Integer spaceType = space.getSpaceType();
        SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getEnumByValue(spaceType);
        // 3. 需要创建
        if (add) {
            ThrowUtils.throwIf(spaceName == null, ErrorCode.PARAMS_ERROR, "空间名称不能为空");
            ThrowUtils.throwIf(spaceLevel == null, ErrorCode.PARAMS_ERROR, "空间等级不能为空");
            ThrowUtils.throwIf(spaceType == null, ErrorCode.PARAMS_ERROR, "空间类型不能为空");
        }
        // 4. 修改数据时，如果要改空间级别
        if (spaceLevel != null && spaceLevelEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间等级错误");
        }
        // 空间名称
        if (spaceName != null && spaceName.length() > 20) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间名称过长");
        }
        // 空间类型
        if (spaceType != null && spaceTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间类型不存在");
        }

    }

    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        // 初始化 QueryWrapper
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();

        // 1. 如果请求参数为空，直接返回空的查询条件（查询所有）
        if (spaceQueryRequest == null) {
            return queryWrapper;
        }

        // 2. 从请求对象中提取所有查询字段
        Long id = spaceQueryRequest.getId();
        String spaceName = spaceQueryRequest.getSpaceName();
        Long userId = spaceQueryRequest.getUserId();
        Integer spaceLevel = spaceQueryRequest.getSpaceLevel();
        Integer spaceType = spaceQueryRequest.getSpaceType();
        int current = spaceQueryRequest.getCurrent();
        int pageSize = spaceQueryRequest.getPageSize();
        String sortField = spaceQueryRequest.getSortField();
        String sortOrder = spaceQueryRequest.getSortOrder();


        // 4. 基础字段精确/模糊匹配查询
        // eq：等于（精确匹配），like：包含（模糊匹配）
        // 使用了 ObjUtil.isNotEmpty 或 StrUtil.isNotBlank 来判断参数是否传值
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.like(StrUtil.isNotBlank(spaceName), "spaceName", spaceName);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceType), "spaceType", spaceType);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceLevel), "spaceLevel", spaceLevel);


        // 6. 排序处理
        // 第一个参数：是否生效（只有传了 sortField 才排序）
        // 第二个参数：是否升序（true 为升序，false 为降序）
        // 第三个参数：排序字段
        queryWrapper.orderBy(StrUtil.isNotBlank(sortField), sortOrder.equals("ascend"), sortField);

        return queryWrapper;
    }

    @Override
    public SpaceVO getSpaceVO(Space space, HttpServletRequest request) {
        // 1. 对象转封装类（将 Entity 转为 VO，脱敏处理）
        SpaceVO spaceVO = SpaceVO.objToVo(space);

        // 2. 关联查询用户信息
        Long userId = space.getUserId();
        if (userId != null && userId > 0) {
            // 根据空间所属的 userId 查询用户
            User user = userService.getById(userId);

            // 获取用户脱敏后的信息
            UserVO userVO = userService.getUserVO(user);

            // 将用户信息设置到空间 VO 中
            spaceVO.setUserVO(userVO);
        }
        return spaceVO;
    }

    @Override
    public Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request) {
        // 获取原始空间列表
        List<Space> spaceList = spacePage.getRecords();

        // 创建新的分页 VO 对象
        Page<SpaceVO> spaceVOPage = new Page<>(spacePage.getCurrent(), spacePage.getSize(), spacePage.getTotal());

        // 如果列表为空，直接返回
        if (CollUtil.isEmpty(spaceList)) {
            return spaceVOPage;
        }

        // 1. 对象列表 -> 封装对象列表
        List<SpaceVO> spaceVOList = spaceList.stream().map(SpaceVO::objToVo).collect(Collectors.toList());

        // 2. 关联查询用户信息（性能优化关键点）
        // 先提取出所有空间涉及的 userId，去重后放入 Set
        Set<Long> userIdSet = spaceList.stream().map(Space::getUserId).collect(Collectors.toSet());

        // 批量查询这些用户的信息，并以 Map 形式缓存 (userId -> User)
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));

        // 3. 填充信息
        // 遍历空间 VO 列表，从缓存的 Map 中取出对应的用户信息并填充
        spaceVOList.forEach(spaceVO -> {
            Long userId = spaceVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                // 获取该 userId 对应的用户列表（因为 groupBy 返回的是 List，取第一个即可）
                user = userIdUserListMap.get(userId).get(0);
            }
            // 设置脱敏后的用户信息
            spaceVO.setUserVO(userService.getUserVO(user));
        });

        // 将填充好数据的列表设置回分页对象
        spaceVOPage.setRecords(spaceVOList);
        return spaceVOPage;
    }

    /**
     * 根据空间级别，自动填充限额
     *
     * @param space 空间对象
     */
    @Override
    public void fillSpaceBySpaceLevel(Space space) {
        // 根据空间级别，自动填充限额
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(space.getSpaceLevel());
        if (spaceLevelEnum != null) {
            // 获取最大大小
            long maxSize = spaceLevelEnum.getMaxSize();
            if (space.getMaxSize() == null) {
                space.setMaxSize(maxSize);
            }
            // 获取最大数量
            long maxCount = spaceLevelEnum.getMaxCount();
            if (space.getMaxCount() == null) {
                space.setMaxCount(maxCount);
            }
        }
    }

    @Override
    public void checkSpaceAuth(Space space, User loginUser) {
        // 管理员直接放行
        if (userService.isAdmin(loginUser)) {
            return;
        }
        // 私有空间：仅创建者可访问
        if (space.getSpaceType() == 0) {
            Long userId = loginUser.getId();
            ThrowUtils.throwIf(!space.getUserId().equals(userId), ErrorCode.NO_AUTH_ERROR, "无空间权限");
        } else {
            // 团队空间：检查是否为团队成员
            SpaceUser spaceUser = spaceUserService.lambdaQuery()
                    .eq(SpaceUser::getSpaceId, space.getId())
                    .eq(SpaceUser::getUserId, loginUser.getId())
                    .one();
            ThrowUtils.throwIf(spaceUser == null, ErrorCode.NO_AUTH_ERROR, "无空间权限");
        }
    }
}




