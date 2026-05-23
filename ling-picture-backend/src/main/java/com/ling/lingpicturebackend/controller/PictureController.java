package com.ling.lingpicturebackend.controller;

import com.ling.lingpicturebackend.model.auth.annotation.SaCheckPermission;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.ling.lingpicturebackend.annotation.AuthCheck;
import com.ling.lingpicturebackend.api.aliyunai.AliYunAiApi;
import com.ling.lingpicturebackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.ling.lingpicturebackend.api.aliyunai.model.GetOutPaintingTaskResponse;
import com.ling.lingpicturebackend.model.dto.picture.*;
import com.ling.lingpicturebackend.model.file.AiRecognizePictureResult;
import com.ling.lingpicturebackend.common.BaseResponse;
import com.ling.lingpicturebackend.common.ResultUtils;
import com.ling.lingpicturebackend.constant.UserConstant;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.manager.AiManager;
import com.ling.lingpicturebackend.manager.CacheManager;
import com.ling.lingpicturebackend.manager.SpaceUserAuthManager;
import com.ling.lingpicturebackend.model.auth.SpaceUserPermissionConstant;
import com.ling.lingpicturebackend.model.auth.StpKit;
import com.ling.lingpicturebackend.service.*;
import com.ling.lingpicturebackend.model.entits.Picture;
import com.ling.lingpicturebackend.model.entits.PictureTagCategory;
import com.ling.lingpicturebackend.model.entits.Space;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.enums.PictureReviewStatusEnum;
import com.ling.lingpicturebackend.model.vo.PictureVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

/**
 * 图片管理控制器
 * 负责处理图片的上传、更新等业务请求
 */
@Slf4j
@RestController
@RequestMapping("/picture")
@Tag(name = "图片管理", description = "图片上传、查询、编辑等接口")
public class PictureController {

    @Resource
    private PictureService pictureService;

    @Resource
    private UserService userService;

    @Resource
    private AiManager aiManager;

    @Resource
    private TagService tagService;

    @Resource
    private CategoryService categoryService;

    @Resource
    private CacheManager cacheManager;

    @Resource
    private SpaceService spaceService;

    @Resource
    private TransactionTemplate transactionTemplate;

    @Resource
    private AliYunAiApi aliYunAiApi;

    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    /**
     * 上传图片接口
     * 支持新增图片和更新已有图片两种场景
     *
     * @param multipartFile        前端上传的图片文件
     * @param pictureUploadRequest 请求参数（包含图片 ID，用于判断是否更新）
     * @param request              HTTP 请求对象，用于获取当前登录用户信息
     * @return 上传成功后的图片详细信息（包含 URL、宽高、格式等）
     */
    @PostMapping("/upload")
    @Operation(summary = "上传图片", description = "上传图片到 COS 并记录到数据库，支持新增和更新")
    @SaCheckPermission(value = SpaceUserPermissionConstant.PICTURE_UPLOAD)
    public BaseResponse<PictureVO> uploadPicture(
            @RequestPart("file") MultipartFile multipartFile,
            @RequestParam(value = "spaceId", required = false) Long spaceId,
            @RequestPart(value = "pictureUploadRequest", required = false) PictureUploadRequest pictureUploadRequest,
            @RequestParam(value = "tags", required = false) String tagsStr,
            @RequestParam(value = "category", required = false) String category,
            HttpServletRequest request) {

        // 1. 获取当前登录用户信息
        User loginUser = userService.getLoginUser(request);

        // 2. 统一保证对象非空
        if (pictureUploadRequest == null) {
            pictureUploadRequest = new PictureUploadRequest();
        }

        // 优先使用 query 参数 spaceId；没有就保留 requestPart 里的 spaceId
        if (spaceId != null) {
            pictureUploadRequest.setSpaceId(spaceId);
            log.info("[上传图片] 使用 query 参数 spaceId: {}", spaceId);
        } else {
            log.info("[上传图片] 使用 requestPart spaceId: {}", pictureUploadRequest.getSpaceId());
        }

        // 3. 调用 Service 层处理（已封装参数兼容和标签统计）
        PictureVO pictureVO = pictureService.uploadPictureWithStats(
                multipartFile,
                pictureUploadRequest,
                tagsStr,
                category,
                loginUser
        );

        // 4. 返回处理结果
        return ResultUtils.success(pictureVO);
    }
    /*
    * 通过URL上传图片
    *
    * */
    @PostMapping("/upload/url")
    @Operation(summary = "通过URL上传图片", description = "通过URL上传图片到 COS 并记录到数据库")
    @SaCheckPermission(value = SpaceUserPermissionConstant.PICTURE_UPLOAD)
    public BaseResponse<PictureVO> uploadPictureByUrl(@RequestBody PictureUploadRequest pictureUploadRequest
    , HttpServletRequest request){
        User loginUser = userService.getLoginUser(request);
        String fileUrl = pictureUploadRequest.getFileUrl();
        PictureVO pictureVO = pictureService.uploadPicture(fileUrl,pictureUploadRequest,loginUser);
        return ResultUtils.success(pictureVO);
    }

    /**
     * AI识别图片内容
     * 上传成功后调用，获取AI生成的简介、标签和分类
     *
     * @param pictureId 图片ID
     * @return AI识别结果
     */
    @PostMapping("/ai/recognize")
    @Operation(summary = "AI识别图片", description = "上传图片后调用AI服务生成简介、标签和分类")
    public BaseResponse<AiRecognizePictureResult> aiRecognizePicture(
            @RequestParam Long pictureId,
            HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR);

        // 2. 获取当前登录用户
        User loginUser = userService.getLoginUser(request);

        // 3. 查询图片信息
        Picture picture = pictureService.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");

        // 4. 权限校验
        // 已经改为Sa-Token权限控制
        // pictureService.checkPictureAuth(picture, loginUser);

        // 5. 调用AI服务识别图片
        String imageUrl = picture.getUrl();
        AiRecognizePictureResult aiResult = aiManager.recognizePicture(imageUrl);

        if (aiResult == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI识别失败，请稍后重试");
        }

        return ResultUtils.success(aiResult);
    }

    /**
     * 应用AI识别结果
     * 用户确认AI生成的内容后，更新到图片记录中
     *
     * @param pictureId 图片ID
     * @param aiResult  AI识别结果
     * @return 操作结果
     */
    @PostMapping("/ai/apply")
    @Operation(summary = "应用AI识别结果", description = "将AI生成的简介、标签和分类应用到图片")
    public BaseResponse<Boolean> applyAiResult(
            @RequestParam Long pictureId,
            @RequestBody AiRecognizePictureResult aiResult,
            HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(aiResult == null, ErrorCode.PARAMS_ERROR);

        // 2. 获取当前登录用户
        User loginUser = userService.getLoginUser(request);

        // 3. 调用 Service 层处理（已封装图片更新和标签统计）
        pictureService.applyAiResultWithStats(pictureId, aiResult, loginUser);

        return ResultUtils.success(true);
    }

    /*
     * 删除图片
     * */
    @PostMapping("/delete")
    @Operation(summary = "删除图片", description = "删除图片")
    @SaCheckPermission(value = SpaceUserPermissionConstant.PICTURE_DELETE)
    public BaseResponse<Boolean> deletePicture(@RequestBody PictureDeleteRequest deleteRequest,
                                               HttpServletRequest request) {
        // 1. 参数校验
        log.info("删除图片请求参数：deleteRequest={}", deleteRequest);
        ThrowUtils.throwIf(deleteRequest == null, ErrorCode.PARAMS_ERROR, "请求体不能为空");
        ThrowUtils.throwIf(deleteRequest.getId() == null, ErrorCode.PARAMS_ERROR, "图片ID不能为空");
        ThrowUtils.throwIf(deleteRequest.getId() <= 0, ErrorCode.PARAMS_ERROR, "图片ID必须大于0");

        // 2. 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        long id = deleteRequest.getId();

        // 3. 查询图片并校验权限
        Picture oldPicture = pictureService.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        // 已经改为Sa-Token权限控制
//        pictureService.checkPictureAuth(oldPicture, loginUser);

        // 4. 使用事务删除图片和释放空间额度
        Long spaceId = oldPicture.getSpaceId();
        Long picSize = oldPicture.getPicSize();
        
        transactionTemplate.execute(status -> {
            // 删除图片
            boolean result = pictureService.removeById(id);
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);

            // 释放额度
            if (spaceId != null) {
                boolean update = spaceService.lambdaUpdate()
                        .eq(Space::getId, spaceId)
                        .setSql("totalSize = totalSize - " + picSize)
                        .setSql("totalCount = totalCount - 1")
                        .update();
                ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
            }
            return true;
        });

        return ResultUtils.success(true);
    }

    /*
     * 更新图片(仅管理员可用)
     * */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "更新图片", description = "更新图片元数据")
    public BaseResponse<Boolean> updatePicture(@RequestBody PictureUpdateRequest pictureUpdateRequest, HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(pictureUpdateRequest == null || pictureUpdateRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);

        // 2. 获取当前登录用户
        User loginUser = userService.getLoginUser(request);

        // 3. 调用 Service 层处理（已封装DTO转换、权限校验、审核参数）
        pictureService.updatePicture(pictureUpdateRequest, loginUser);

        return ResultUtils.success(true);
    }

    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE) // 限制仅管理员可查看原始数据
    @Operation(summary = "管理员查看图片详情", description = "查看图片完整信息，包含系统字段")
    public BaseResponse<Picture> getPictureById(long id, HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);

        // 2. 查询数据库
        Picture picture = pictureService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);

        // 3. 返回原始对象
        return ResultUtils.success(picture);
    }

    /**
     * 根据 ID 获取图片详情（封装类，普通用户可用）
     * 返回脱敏后的 VO 对象，并关联了上传者的用户信息
     *
     * @param id      图片 ID
     * @param request HTTP 请求对象
     * @return 封装后的图片视图对象
     */
    @GetMapping("/get/vo")
    @Operation(summary = "查看图片详情", description = "查看图片信息及上传者信息")
    public BaseResponse<PictureVO> ById(long id, HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);

        // 2. 查询数据库获取原始数据
        Picture picture = pictureService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在，ID: " + id);

        // 空间权限校验
        Space space = null;
        Long spaceId = picture.getSpaceId();
        if(spaceId != null){
            // 已经改为Sa-Token权限控制
            boolean hasPermission = StpKit.SPACE.hasPermission(SpaceUserPermissionConstant.PICTURE_VIEW);
            ThrowUtils.throwIf(!hasPermission, ErrorCode.NO_AUTH_ERROR, "无权限访问空间图片");
            space = spaceService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        }
        // 获取权限列表
        User loginUser = userService.getLoginUser(request);
        List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
        PictureVO pictureVO = pictureService.getPictureVO(picture, request);
        pictureVO.setPermissionList(permissionList);
        // 填充空间类型
        if (space != null) {
            pictureVO.setSpaceType(space.getSpaceType());
        }


        // 3. 获取封装类（Service 层会处理关联查询用户信息）
        return ResultUtils.success(pictureVO);
    }

    /**
     * 分页获取图片列表（原始数据，仅管理员可用）
     * 管理员后台管理使用，返回完整字段
     *
     * @param pictureQueryRequest 查询条件（包含分页参数）
     * @param request             HTTP 请求对象
     * @return 图片分页数据
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "管理员分页查询图片", description = "后台管理用，返回原始数据")
    public BaseResponse<Page<Picture>> listPictureByPage(@RequestBody PictureQueryRequest pictureQueryRequest,
                                                         HttpServletRequest request) {
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();

        // 查询数据库（使用 MyBatis-Plus 分页插件）
        Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                pictureService.getQueryWrapper(pictureQueryRequest));
        return ResultUtils.success(picturePage);
    }

    /**
     * 分页获取图片列表（封装类，普通用户可用）
     * 前端页面展示使用，返回脱敏数据并关联用户信息
     *
     * @param pictureQueryRequest 查询条件
     * @param request             HTTP 请求对象
     * @return 图片分页数据（VO）
     */
    @PostMapping("/list/page/vo")
    @Operation(summary = "分页查询图片列表", description = "前端展示用，返回脱敏数据")
    public BaseResponse<Page<PictureVO>> listPictureVOByPage(@RequestBody PictureQueryRequest pictureQueryRequest,
                                                             HttpServletRequest request) {
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();

        // 限制爬虫：防止恶意用户一次性拉取过多数据，控制单次请求负载
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        // 空间权限校验
        Long spaceId = pictureQueryRequest.getSpaceId();
        // 公开图库
        if(spaceId == null){
            // 普通用户默认只能查看已过审的公开数据
            pictureQueryRequest.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            pictureQueryRequest.setNullSpaceId(true);
        } else {
            // 私有空间：调用 Sa-Token 层校验空间权限并设置查询条件
            boolean hasPermission = StpKit.SPACE.hasPermission(SpaceUserPermissionConstant.PICTURE_VIEW);
            ThrowUtils.throwIf(!hasPermission, ErrorCode.NO_AUTH_ERROR);
        }

        // 查询数据库
        Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                pictureService.getQueryWrapper(pictureQueryRequest));

        // 获取封装类（批量关联用户信息，优化性能）
        return ResultUtils.success(pictureService.getPictureVOPage(picturePage, request));
    }

    /**
     * 分页获取图片列表（带多级缓存：本地 Caffeine + Redis）
     * 包含：防缓存击穿（分布式锁）、防缓存穿透（空值缓存）、防缓存雪崩（随机过期时间）
     * 缓存开关由配置文件 cache.enabled 控制，初始为 false（直查数据库）
     *
     * @param pictureQueryRequest 查询条件
     * @param request             HTTP 请求对象
     * @return 图片分页数据（VO）
     */
    @PostMapping("/list/page/vo/cache")
    @Operation(summary = "分页查询图片列表（带多级缓存）", description = "前端展示用，返回脱敏数据，使用本地缓存 + Redis 二级缓存加速（受开关控制）")
    public BaseResponse<Page<PictureVO>> listPictureVOByPageWithCache(@RequestBody PictureQueryRequest pictureQueryRequest,
                                                                      HttpServletRequest request) {
        // 检查缓存开关
        if (!cacheManager.isCacheEnabled()) {
            log.info("[缓存已关闭] 降级为直接查询数据库");
            return listPictureVOByPage(pictureQueryRequest, request);
        }
        
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();

        // 限制爬虫：防止恶意用户一次性拉取过多数据
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);

        // 调用 Service 层校验空间权限并设置查询条件
        try {
            boolean hasPermission = StpKit.SPACE.hasPermission(SpaceUserPermissionConstant.PICTURE_VIEW);
            ThrowUtils.throwIf(!hasPermission, ErrorCode.NO_AUTH_ERROR);
        } catch (NotPermissionException e) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }

        // 构建缓存 Key
        String cacheKey = cacheManager.buildCacheKey("picture:list", pictureQueryRequest);

        // ==================== 第一步：查询本地缓存 ====================
        String localCacheValue = cacheManager.getFromLocalCache(cacheKey);
        if (localCacheValue != null) {
            log.info("[本地缓存命中] Key: {}", cacheKey);
            Page<PictureVO> pictureVOPage = cacheManager.deserialize(localCacheValue, Page.class);
            return ResultUtils.success(pictureVOPage);
        }

        // ==================== 第二步：查询 Redis 缓存 ====================
        String redisCacheValue = cacheManager.getFromRedis(cacheKey);
        if (redisCacheValue != null) {
            log.info("[Redis缓存命中] Key: {}", cacheKey);
            cacheManager.putToLocalCache(cacheKey, redisCacheValue);
            Page<PictureVO> pictureVOPage = cacheManager.deserialize(redisCacheValue, Page.class);
            return ResultUtils.success(pictureVOPage);
        }

        // ==================== 第三步：缓存未命中，判断是否需要加锁 ====================
        // 判断是否为热点数据：第一页且每页数量<=10，视为热点数据
        boolean isHotData = (current == 1 && size <= 10);
        
        if (isHotData) {
            // 热点数据：使用分布式锁防止缓存击穿
            log.info("[热点数据] 尝试获取分布式锁，Key: {}", cacheKey);
            return queryWithLock(cacheKey, current, size, pictureQueryRequest, request);
        } else {
            // 普通数据：直接查询数据库（允许多个请求同时查，提高并发）
            log.info("[普通数据] 直接查询数据库，Key: {}", cacheKey);
            Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                    pictureService.getQueryWrapper(pictureQueryRequest));
            Page<PictureVO> pictureVOPage = pictureService.getPictureVOPage(picturePage, request);

            // 写入缓存（随机过期时间防雪崩）
            if (pictureVOPage != null && pictureVOPage.getRecords() != null && !pictureVOPage.getRecords().isEmpty()) {
                String jsonValue = cacheManager.serialize(pictureVOPage);
                cacheManager.putToLocalCache(cacheKey, jsonValue);
                cacheManager.putToRedis(cacheKey, jsonValue, false);  // false表示普通数据
                log.info("[缓存写入] Key: {}", cacheKey);
            }

            return ResultUtils.success(pictureVOPage);
        }
    }

    /**
     * 带锁查询（用于热点数据，防止缓存击穿）
     */
    private BaseResponse<Page<PictureVO>> queryWithLock(
            String cacheKey,
            long current,
            long size,
            PictureQueryRequest pictureQueryRequest,
            HttpServletRequest request) {
        
        String lockKey = "cache:lock:" + cacheKey;
        boolean locked = cacheManager.tryLock(lockKey);

        try {
            if (locked) {
                // 获取到锁，查询数据库
                log.info("[获取到锁] 查询数据库，Key: {}", cacheKey);
                Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                        pictureService.getQueryWrapper(pictureQueryRequest));
                Page<PictureVO> pictureVOPage = pictureService.getPictureVOPage(picturePage, request);

                if (pictureVOPage != null && pictureVOPage.getRecords() != null && !pictureVOPage.getRecords().isEmpty()) {
                    // 有数据，写入缓存
                    String jsonValue = cacheManager.serialize(pictureVOPage);
                    cacheManager.putToLocalCache(cacheKey, jsonValue);
                    cacheManager.putToRedis(cacheKey, jsonValue, true);  // true表示热点数据
                    log.info("[缓存写入] Key: {}", cacheKey);
                } else {
                    // 无数据，缓存空值（防止缓存穿透）
                    cacheManager.putToLocalCache(cacheKey, "__EMPTY__");
                    cacheManager.putToRedis(cacheKey, "__EMPTY__", false);
                    log.info("[空值缓存] Key: {}, 防止缓存穿透", cacheKey);
                }

                return ResultUtils.success(pictureVOPage);
            } else {
                // 未获取到锁，等待后重试从缓存读取
                log.info("[未获取到锁] 等待其他线程加载数据，Key: {}", cacheKey);
                Thread.sleep(100);

                // 重试从 Redis 读取
                String retryValue = cacheManager.getFromRedis(cacheKey);
                if (retryValue != null) {
                    cacheManager.putToLocalCache(cacheKey, retryValue);
                    Page<PictureVO> pictureVOPage = cacheManager.deserialize(retryValue, Page.class);
                    return ResultUtils.success(pictureVOPage);
                }

                // 仍然没有，降级为直接查询数据库
                log.warn("[缓存降级] 直接查询数据库，Key: {}", cacheKey);
                Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                        pictureService.getQueryWrapper(pictureQueryRequest));
                Page<PictureVO> pictureVOPage = pictureService.getPictureVOPage(picturePage, request);
                return ResultUtils.success(pictureVOPage);
            }
        } catch (InterruptedException e) {
            log.error("[等待中断] Key: {}", cacheKey, e);
            Thread.currentThread().interrupt();
            // 降级查询
            Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                    pictureService.getQueryWrapper(pictureQueryRequest));
            Page<PictureVO> pictureVOPage = pictureService.getPictureVOPage(picturePage, request);
            return ResultUtils.success(pictureVOPage);
        } finally {
            // 释放锁
            if (locked) {
                cacheManager.releaseLock(lockKey);
            }
        }
    }

    /**
     * 编辑图片信息（普通用户可用）
     * 允许用户修改自己上传的图片简介、名称、标签等（不含文件本身）
     *
     * @param pictureEditRequest 编辑请求参数
     * @param request            HTTP 请求对象
     * @return 操作结果
     */
    @PostMapping("/edit")
    @Operation(summary = "编辑图片信息", description = "修改图片元数据")
    @SaCheckPermission(value = SpaceUserPermissionConstant.PICTURE_EDIT)
    public BaseResponse<Boolean> editPicture(@RequestBody PictureEditRequest pictureEditRequest,
                                             HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(pictureEditRequest == null || pictureEditRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);

        // 2. 获取当前登录用户
        User loginUser = userService.getLoginUser(request);

        // 3. 调用 Service 层处理（已封装DTO转换、权限校验、审核参数）
        pictureService.editPicture(pictureEditRequest, loginUser);

        return ResultUtils.success(true);
    }

    /**
     * 获取预设的标签和分类列表
     * 用于前端在搜索或上传图片时提供快速选择
     *
     * @return 标签列表和分类列表
     */
    @GetMapping("/tag_category")
    @Operation(summary = "获取预设标签和分类", description = "返回固定的标签和分类选项，便于用户筛选")
    public BaseResponse<PictureTagCategory> listPictureTagCategory() {
        // 1. 创建封装对象
        PictureTagCategory pictureTagCategory = new PictureTagCategory();

        // 2. 定义标签列表 (可根据后续业务需求增删)
        List<String> tagList = Arrays.asList(
                "热门", "搞笑", "生活", "高清", "艺术", "校园", "背景", "简历", "创意", "风景", "人物"
        );

        // 3. 定义分类列表 (可根据后续业务需求增删)
        List<String> categoryList = Arrays.asList(
                "模板", "电商", "表情包", "素材", "海报", "插画", "摄影"
        );

        // 4. 将数据填充到对象中
        pictureTagCategory.setTagList(tagList);
        pictureTagCategory.setCategoryList(categoryList);

        // 5. 返回结果
        return ResultUtils.success(pictureTagCategory);
    }

    /*
    * 图片审核 (管理员可用)
    *
    * */
    @PostMapping("/review")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "图片审核", description = "管理员审核图片")
    public BaseResponse<Boolean> doReviewPicture(@RequestBody PictureReviewRequest pictureReviewRequest,
                                                 HttpServletRequest request){
        // 1. 参数校验
        if (pictureReviewRequest == null || pictureReviewRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 2. 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        // 3. 调用Service进行审核
        pictureService.doPictureReview(pictureReviewRequest, loginUser);
        return ResultUtils.success(true);
    }

    /**
     * 手动刷新缓存（仅管理员可用）
     * 当图片数据发生频繁变更时，管理员可调用此接口清除旧缓存
     * 下次查询时会自动从数据库加载最新数据并重新写入缓存
     *
     * @param request HTTP 请求对象
     * @return 操作结果
     */
    @PostMapping("/cache/refresh")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "手动刷新图片缓存", description = "清除所有图片列表缓存，确保数据一致性，仅管理员可用")
    public BaseResponse<Boolean> refreshPictureCache(HttpServletRequest request) {
        // 1. 权限校验（由 @AuthCheck 注解自动完成）
        User loginUser = userService.getLoginUser(request);
        log.info("[缓存刷新] 管理员 {} 发起缓存刷新操作", loginUser.getId());

        // 2. 清除所有图片列表相关的缓存（按前缀批量删除）
        cacheManager.invalidateCacheByPrefix("picture:list");

        log.info("[缓存刷新] 缓存清除成功");
        return ResultUtils.success(true);
    }

    /**
     * 获取缓存开关状态（仅管理员可用）
     */
    @GetMapping("/cache/status")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "查看缓存开关状态", description = "管理员查看当前缓存是否开启")
    public BaseResponse<Boolean> getCacheStatus(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        boolean enabled = cacheManager.isCacheEnabled();
        log.info("[缓存状态查询] 管理员 {} 查询缓存状态，当前: {}", loginUser.getId(), enabled ? "已开启" : "已关闭");
        return ResultUtils.success(enabled);
    }

    /**
     * 批量抓取并上传图片（仅管理员可用）
     * 通过搜索引擎批量抓取图片并上传到 COS
     *
     * @param requestDTO 批量抓取请求参数
     * @param request    HTTP 请求对象
     * @return 成功上传的图片列表
     */
    @PostMapping("/upload/batch")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @Operation(summary = "批量抓取上传图片", description = "管理员通过搜索引擎批量抓取图片并上传，仅管理员可用")
    public BaseResponse<List<PictureVO>> uploadPictureByBatch(
            @RequestBody PictureUploadByBatchRequeset requestDTO,
            HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(requestDTO == null, ErrorCode.PARAMS_ERROR);

        // 2. 获取当前登录管理员
        User loginUser = userService.getLoginUser(request);

        // 3. 调用批量抓取服务
        log.info("[批量抓取接口] 管理员 {} 发起批量抓取，搜索词: {}, 数量: {}",
                loginUser.getId(), requestDTO.getSearchText(), requestDTO.getCount());

        List<PictureVO> pictureVOList = pictureService.uploadPictureByBatch(requestDTO, loginUser);

        log.info("[批量抓取接口] 返回结果，成功上传 {} 张图片", pictureVOList.size());
        return ResultUtils.success(pictureVOList);
    }

    /**
     * 根据颜色搜索图片
     *
     * @param requestDTO 颜色搜索请求参数
     * @param request    HTTP 请求对象
     * @return 符合条件的图片列表
     */
    @PostMapping("/search/color")
    @Operation(summary = "根据颜色搜索图片", description = "根据图片主色调搜索图片")
    @SaCheckPermission(value = SpaceUserPermissionConstant.PICTURE_VIEW)
    public BaseResponse<List<PictureVO>> searchPictureByColor(
            @RequestBody SearchPictureByPictureRequest requestDTO,
            HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(requestDTO == null || StrUtil.isBlank(requestDTO.getPicColor()), ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(requestDTO.getSpaceId() == null, ErrorCode.PARAMS_ERROR, "空间ID不能为空");

        // 2. 获取登录用户
        User loginUser = userService.getLoginUser(request);

        // 3. 调用服务层方法进行颜色搜索
        List<PictureVO> pictureVOList = pictureService.searchPictureByColor(
                requestDTO.getSpaceId(),
                requestDTO.getPicColor(),
                loginUser
        );

        return ResultUtils.success(pictureVOList);
    }

    /**
     * 刷新历史数据，为所有图片添加主色调
     *
     * @param spaceId 空间 ID
     * @param request HTTP 请求对象
     * @return 更新的图片数量
     */
    @PostMapping("/refresh/color")
    @Operation(summary = "刷新图片主色调", description = "为空间内所有图片添加主色调")
    @SaCheckPermission(value = SpaceUserPermissionConstant.PICTURE_EDIT)
    public BaseResponse<Integer> refreshPictureColor(
            @RequestParam Long spaceId,
            HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(spaceId == null, ErrorCode.PARAMS_ERROR, "空间ID不能为空");

        // 2. 获取登录用户
        User loginUser = userService.getLoginUser(request);

        // 3. 调用服务层方法刷新主色调
        int updatedCount = pictureService.refreshPictureColor(spaceId, loginUser);

        return ResultUtils.success(updatedCount);
    }

    /**
     * 批量编辑图片
     *
     * @param pictureEditByBatchRequest 批量编辑请求参数
     * @param request                   HTTP 请求对象
     * @return 操作结果
     */
    @PostMapping("/edit/batch")
    @Operation(summary = "批量编辑图片", description = "批量更新图片分类、标签、简介")
    @SaCheckPermission(value = SpaceUserPermissionConstant.PICTURE_EDIT)
    public BaseResponse<Boolean> editPictureByBatch(
            @RequestBody PictureEditByBatchRequest pictureEditByBatchRequest,
            HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(pictureEditByBatchRequest == null, ErrorCode.PARAMS_ERROR);

        // 2. 获取登录用户
        User loginUser = userService.getLoginUser(request);

        // 3. 调用服务层方法批量编辑
        pictureService.editPictureByBatch(pictureEditByBatchRequest, loginUser);

        return ResultUtils.success(true);
    }

    /**
     * 创建 AI 扩图任务
     *
     * @param createPictureOutPaintingTaskRequest 扩图任务请求参数
     * @param request                             HTTP 请求对象
     * @return 扩图任务响应
     */
    @PostMapping("/out_painting/create_task")
    @Operation(summary = "创建扩图任务", description = "调用阿里云AI服务创建图片扩图任务")
    @SaCheckPermission(value = SpaceUserPermissionConstant.PICTURE_EDIT)
    public BaseResponse<CreateOutPaintingTaskResponse> createPictureOutPaintingTask(
            @RequestBody CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest,
            HttpServletRequest request) {
        // 1. 参数校验
        ThrowUtils.throwIf(createPictureOutPaintingTaskRequest == null || createPictureOutPaintingTaskRequest.getId() == null, ErrorCode.PARAMS_ERROR);

        // 2. 获取登录用户
        User loginUser = userService.getLoginUser(request);

        // 3. 调用服务层方法创建扩图任务
        CreateOutPaintingTaskResponse response = pictureService.createPictureOutPaintingTask(createPictureOutPaintingTaskRequest, loginUser);

        return ResultUtils.success(response);
    }

    /**
     * 查询 AI 扩图任务
     *
     * @param taskId 任务 ID
     * @return 扩图任务响应
     */
    @GetMapping("/out_painting/get_task")
    @Operation(summary = "查询扩图任务", description = "查询阿里云AI服务的扩图任务状态和结果")
    public BaseResponse<GetOutPaintingTaskResponse> getPictureOutPaintingTask(
            @RequestParam String taskId) {
        // 1. 参数校验
        ThrowUtils.throwIf(StrUtil.isBlank(taskId), ErrorCode.PARAMS_ERROR);

        // 2. 调用 AI API 查询任务结果
        GetOutPaintingTaskResponse task = aliYunAiApi.getOutPaintingTask(taskId);

        return ResultUtils.success(task);
    }

}
