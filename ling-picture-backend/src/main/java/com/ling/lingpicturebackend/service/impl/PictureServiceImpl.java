package com.ling.lingpicturebackend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ling.lingpicturebackend.api.aliyunai.AliYunAiApi;
import com.ling.lingpicturebackend.api.aliyunai.model.CreateOutPaintingTaskRequest;
import com.ling.lingpicturebackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.manager.CosManager;
import com.ling.lingpicturebackend.manager.FileManager;
import com.ling.lingpicturebackend.manager.upload.FilePictureUpload;
import com.ling.lingpicturebackend.manager.upload.UploadPictureTemplate;
import com.ling.lingpicturebackend.manager.upload.UrlPictureUpload;
import com.ling.lingpicturebackend.model.dto.picture.*;
import com.ling.lingpicturebackend.service.*;
import com.ling.lingpicturebackend.model.entits.Picture;
import com.ling.lingpicturebackend.model.entits.Space;
import com.ling.lingpicturebackend.model.entits.SpaceUser;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.enums.PictureReviewStatusEnum;
import com.ling.lingpicturebackend.model.enums.SpaceRoleEnum;
import com.ling.lingpicturebackend.model.enums.SpaceTypeEnum;
import com.ling.lingpicturebackend.model.enums.UserRoleEnum;
import com.ling.lingpicturebackend.model.file.AiRecognizePictureResult;
import com.ling.lingpicturebackend.model.file.UploadPictureResult;
import com.ling.lingpicturebackend.model.vo.PictureVO;
import com.ling.lingpicturebackend.model.vo.UserVO;
import com.ling.lingpicturebackend.mapper.PictureMapper;
import com.ling.lingpicturebackend.utils.ColorSimilarUtils;
import com.ling.lingpicturebackend.utils.ImageFormatConverter;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author a1620
 * @description 针对表【picture(图片)】的数据库操作Service实现
 * @createDate 2026-04-05 18:04:06
 */
@Slf4j
@Service
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
        implements PictureService {

    @Resource
    private FileManager fileManager;
    @Resource
    private UserService userService;
    @Resource
    private FilePictureUpload filePictureUpload;
    @Resource
    private UrlPictureUpload urlPictureUpload;
    @Resource
    private SpaceService spaceService;
    @Resource
    private SpaceUserService spaceUserService;
    @Resource
    private TagService tagService;
    @Resource
    private CategoryService categoryService;
    @Resource
    private TransactionTemplate transactionTemplate;
    @Resource
    private AliYunAiApi aliYunAiApi;
    @Resource
    private CosManager cosManager;

    /**
     * 上传图片业务方法
     *
     * @param inputSource          前端上传的文件流
     * @param pictureUploadRequest 包含图片 ID 的请求对象（用于判断是否更新）
     * @param loginUser            当前登录的用户信息
     * @return 封装好的图片视图对象 (VO)
     */
    @Override
    public PictureVO uploadPicture(Object inputSource,
                                   PictureUploadRequest pictureUploadRequest,
                                   User loginUser) {

        // 1. 权限校验：确保用户已登录
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);


        // 2. 获取图片 ID 和 spaceId,用于后续判断
        Long pictureId = null;
        Long spaceId = null;
        if (pictureUploadRequest != null) {
            pictureId = pictureUploadRequest.getId();
            spaceId = pictureUploadRequest.getSpaceId();
        }
        
        // 不再自动关联默认空间：
        // 仅当前端显式传入 spaceId 时，才按个人空间上传；
        // 否则按公共图库上传（spaceId = null）。

        log.info("[上传参数] pictureId: {}, spaceId: {}, 完整请求: {}", pictureId, spaceId, pictureUploadRequest);

        // 如果传了 spaceId，校验空间是否存在和权限
        if (spaceId != null) {
            ThrowUtils.throwIf(spaceId <= 0, ErrorCode.PARAMS_ERROR, "空间不存在");
            Space space = spaceService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            // 校验空间权限
            if (!loginUser.getId().equals(space.getUserId())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有空间权限");
            }
            // 校验空间额度
            if (space.getTotalCount() >= space.getMaxCount()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "空间条数不足");
            }
            if (space.getTotalSize() >= space.getMaxSize()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "空间大小不足");
            }
        }
        // 保存 pictureId 的 final 副本，用于 lambda 表达式
        final Long finalPictureId = pictureId;

        // 3. 更新前置检查：如果是更新操作，必须确保旧图片记录存在于数据库中
        if (pictureId != null) {
            // 3.2 校验是否为本人或者管理员(本人和管理才能更新图片)
            Picture oldPicture = this.getById(pictureId);
            // 如果不存在，直接抛出异常，阻止后续操作
            ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
            
            // 判断权限：本人、系统管理员、或团队空间管理员
            boolean isOwner = loginUser.getId().equals(oldPicture.getUserId());
            boolean isSystemAdmin = UserRoleEnum.ADMIN.equals(loginUser.getUserRole());
            boolean hasSpacePermission = false;
            
            // 如果是团队空间图片，检查空间权限
            if (oldPicture.getSpaceId() != null) {
                Space space = spaceService.getById(oldPicture.getSpaceId());
                if (space != null && SpaceTypeEnum.TEAM.equals(SpaceTypeEnum.getEnumByValue(space.getSpaceType()))) {
                    SpaceUser spaceUser = spaceUserService.lambdaQuery()
                            .eq(SpaceUser::getSpaceId, oldPicture.getSpaceId())
                            .eq(SpaceUser::getUserId, loginUser.getId())
                            .one();
                    // 编辑者或管理员都可以编辑图片
                    if (spaceUser != null && (SpaceRoleEnum.EDITOR.getValue().equals(spaceUser.getSpaceRole()) 
                            || SpaceRoleEnum.ADMIN.getValue().equals(spaceUser.getSpaceRole()))) {
                        hasSpacePermission = true;
                    }
                }
            }
            
            if (!isOwner && !isSystemAdmin && !hasSpacePermission) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限操作");
            }
            // 3.3 校验空间是否一致
            // 如果没传spaceId，则复用原有图片的spaceId
            // 3.3 校验空间是否一致
            // 没传 spaceId，则复用原有图片的 spaceId
            if (spaceId == null) {
                if (oldPicture.getSpaceId() != null) {
                    spaceId = oldPicture.getSpaceId();
                }
            } else {
                // 传了 spaceId，必须和原有图片一致
                if (cn.hutool.core.util.ObjUtil.notEqual(spaceId, oldPicture.getSpaceId())) {
                    throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间 id 不一致");
                }
            }
        }

        // 4. 执行文件上传与解析
        // 按照用户 ID 划分存储目录，例如：public/10086/ => 按照空间划分目录
        String uploadPathPrefix;
        if (spaceId == null) {
            uploadPathPrefix = String.format("public/%s", loginUser.getId());
        } else {
            uploadPathPrefix = String.format("space/%s", spaceId);
        }
        // 调用 FileManager 工具类（之前写的 Hutool 代码）
        // 这一步完成了：文件校验 -> 上传到 COS -> 获取图片宽高/大小/格式
        UploadPictureTemplate uploadPictureTemplate = filePictureUpload;
        // 根据inputSource 类型区分上传方式
        if (inputSource instanceof String) {
            uploadPictureTemplate = urlPictureUpload;
        }
        // 调用具体实现类的上传方法
        UploadPictureResult uploadPictureResult = uploadPictureTemplate.uploadPicture(inputSource, uploadPathPrefix);

        // 5. 构造要入库的图片实体信息
        Picture picture = new Picture();
        // 将工具类返回的详细数据填充到实体类中
        picture.setUrl(uploadPictureResult.getUrl());

        // 优先使用手动指定的图片名称，否则使用解析结果
        String picName = uploadPictureResult.getName();
        if (pictureUploadRequest != null && StrUtil.isNotBlank(pictureUploadRequest.getPicName())) {
            picName = pictureUploadRequest.getPicName();
        }
        picture.setName(picName);

        picture.setPicSize(uploadPictureResult.getPicSize());
        picture.setPicWidth(uploadPictureResult.getPicWidth());
        picture.setPicHeight(uploadPictureResult.getPicHeight());
        picture.setPicScale(uploadPictureResult.getPicScale()); // 宽高比
        picture.setPicFormat(uploadPictureResult.getPicFormat());

        // 6. 区分新增与更新逻辑
        if (pictureId != null) {
            // 如果是更新,需要补充 ID 和更新时间 空间Id
            // 注意：更新时不修改 userId，保持原作者不变
            picture.setId(pictureId);
            picture.setEditTime(new Date());
            picture.setSpaceId(spaceId);
        } else {
            // 如果是新增，绑定当前操作人为作者
            picture.setUserId(loginUser.getId());
            // 绑定空间ID（如果前端传了spaceId的话）
            picture.setSpaceId(spaceId);
        }

        // 7. 补充审核参数（个人空间免审核，公共图库走审核）
        if (spaceId != null) {
            // 个人空间：免审核直接通过
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            picture.setReviewerId(loginUser.getId());
            picture.setReviewMessage("个人空间免审核");
            picture.setReviewTime(new Date());
            log.info("[审核] 个人空间图片，免审核直接通过");
        } else {
            // 公共图库：走原审核逻辑
            fillReviewParams(picture, loginUser);
            log.info("[审核] 公共图库图片，走审核流程");
        }

        // 8. 使用事务保存图片和更新空间额度
        Long finalSpaceId = spaceId;
        Picture finalPicture = picture;
        transactionTemplate.execute(status -> {
            // 保存或更新图片
            boolean result = this.saveOrUpdate(finalPicture);
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "图片上传失败");

            // 如果是新增图片且属于某个空间，更新空间额度
            if (finalPictureId == null && finalSpaceId != null) {
                boolean update = spaceService.lambdaUpdate()
                        .eq(Space::getId, finalSpaceId)
                        .setSql("totalSize = totalSize + " + finalPicture.getPicSize())
                        .setSql("totalCount = totalCount + 1")
                        .update();
                ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
            }
            return finalPicture;
        });

        // 9. 转换为 VO 对象返回给前端
        return PictureVO.objToVo(picture);
    }


    /**
     * 构建图片查询条件
     *
     * @param pictureQueryRequest 图片查询请求参数
     * @return 动态构建的 QueryWrapper
     */
    @Override
    public QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest) {
        // 初始化 QueryWrapper
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();

        // 1. 如果请求参数为空，直接返回空的查询条件（查询所有）
        if (pictureQueryRequest == null) {
            return queryWrapper;
        }

        // 2. 从请求对象中提取所有查询字段
        Long id = pictureQueryRequest.getId();
        String name = pictureQueryRequest.getName();
        String introduction = pictureQueryRequest.getIntroduction();
        String category = pictureQueryRequest.getCategory();
        List<String> tags = pictureQueryRequest.getTags();
        Long picSize = pictureQueryRequest.getPicSize();
        Integer picWidth = pictureQueryRequest.getPicWidth();
        Integer picHeight = pictureQueryRequest.getPicHeight();
        Double picScale = pictureQueryRequest.getPicScale();
        String picFormat = pictureQueryRequest.getPicFormat();
        String searchText = pictureQueryRequest.getSearchText();
        Long userId = pictureQueryRequest.getUserId();
        Date startEditTime = pictureQueryRequest.getStartEditTime();
        Date endEditTime = pictureQueryRequest.getEndEditTime();
        // 补充：根据审核字段查询
        Integer reviewStatus = pictureQueryRequest.getReviewStatus();
        String reviewMessage = pictureQueryRequest.getReviewMessage();
        Long reviewerId = pictureQueryRequest.getReviewerId();
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewStatus), "reviewStatus", reviewStatus);
        queryWrapper.like(StrUtil.isNotBlank(reviewMessage), "reviewMessage", reviewMessage);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewerId), "reviewerId", reviewerId);
//         添加时间范围过滤条件 >= startEditTime < endEditTime
        queryWrapper.ge(ObjUtil.isNotEmpty(startEditTime), "editTime", startEditTime);
        queryWrapper.lt(ObjUtil.isNotEmpty(endEditTime) ,"editTime", endEditTime);
        String sortField = pictureQueryRequest.getSortField();
        String sortOrder = pictureQueryRequest.getSortOrder();
        // 补充：根据 spaceId 查询
        Long spaceId = pictureQueryRequest.getSpaceId();
        Boolean nullSpaceId = pictureQueryRequest.getNullSpaceId();
        if (ObjUtil.isNotEmpty(spaceId)) {
            // 查询指定空间
            queryWrapper.eq("spaceId", spaceId);
        } else if (Boolean.TRUE.equals(nullSpaceId)) {
            // 只查询公共图库（spaceId 为 null）
            queryWrapper.isNull("spaceId");
        }
        // 如果两者都为空，则不添加 spaceId 过滤条件（查询所有）

        // 3. 全局搜索逻辑：同时在“名称”或“简介”中搜索关键词
        if (StrUtil.isNotBlank(searchText)) {
            // 需要拼接查询条件 (name LIKE searchText OR introduction LIKE searchText)
            queryWrapper.and(qw -> qw.like("name", searchText)
                    .or()
                    .like("introduction", searchText)
            );
        }

        // 4. 基础字段精确/模糊匹配查询
        // eq：等于（精确匹配），like：包含（模糊匹配）
        // 使用了 ObjUtil.isNotEmpty 或 StrUtil.isNotBlank 来判断参数是否传值
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);
        queryWrapper.like(StrUtil.isNotBlank(introduction), "introduction", introduction);
        queryWrapper.like(StrUtil.isNotBlank(picFormat), "picFormat", picFormat);
        queryWrapper.eq(StrUtil.isNotBlank(category), "category", category);
        queryWrapper.eq(ObjUtil.isNotEmpty(picWidth), "picWidth", picWidth);
        queryWrapper.eq(ObjUtil.isNotEmpty(picHeight), "picHeight", picHeight);
        queryWrapper.eq(ObjUtil.isNotEmpty(picSize), "picSize", picSize);
        queryWrapper.eq(ObjUtil.isNotEmpty(picScale), "picScale", picScale);

        // 5. JSON 数组查询（标签查询）
        // 因为 tags 在数据库里存的是 JSON 字符串（如 ["风景", "建筑"]）
        // 所以这里查询时，要拼接双引号 "\"tag\"" 来精确匹配标签名，避免匹配到包含关系
        if (CollUtil.isNotEmpty(tags)) {
            for (String tag : tags) {
                queryWrapper.like("tags", "\"" + tag + "\"");
            }
        }

        // 6. 排序处理
        // 第一个参数：是否生效（只有传了 sortField 才排序）
        // 第二个参数：是否升序（true 为升序，false 为降序）
        // 第三个参数：排序字段
        queryWrapper.orderBy(StrUtil.isNotBlank(sortField), sortOrder.equals("ascend"), sortField);

        return queryWrapper;
    }

    /**
     * 获取单个图片的封装对象（包含关联的用户信息）
     *
     * @param picture 原始图片实体对象
     * @param request HTTP 请求对象
     * @return 封装后的图片视图对象 (VO)
     */
    @Override
    public PictureVO getPictureVO(Picture picture, HttpServletRequest request) {
        // 1. 对象转封装类（将 Entity 转为 VO，脱敏处理）
        PictureVO pictureVO = PictureVO.objToVo(picture);

        // 2. 关联查询用户信息
        Long userId = picture.getUserId();
        if (userId != null && userId > 0) {
            // 根据图片所属的 userId 查询用户
            User user = userService.getById(userId);

            // 获取用户脱敏后的信息
            UserVO userVO = userService.getUserVO(user);

            // 将用户信息设置到图片 VO 中
            pictureVO.setUserVO(userVO);
        }
        return pictureVO;
    }

    /**
     * 分页获取图片封装对象列表
     * 核心优化：批量查询用户信息，避免 N+1 查询问题
     *
     * @param picturePage 图片的分页数据
     * @param request     HTTP 请求对象
     * @return 封装后的图片分页数据
     */
    @Override
    public Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request) {
        // 获取原始图片列表
        List<Picture> pictureList = picturePage.getRecords();

        // 创建新的分页 VO 对象
        Page<PictureVO> pictureVOPage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());

        // 如果列表为空，直接返回
        if (CollUtil.isEmpty(pictureList)) {
            return pictureVOPage;
        }

        // 1. 对象列表 -> 封装对象列表
        List<PictureVO> pictureVOList = pictureList.stream().map(PictureVO::objToVo).collect(Collectors.toList());

        // 2. 关联查询用户信息（性能优化关键点）
        // 先提取出所有图片涉及的 userId，去重后放入 Set
        Set<Long> userIdSet = pictureList.stream().map(Picture::getUserId).collect(Collectors.toSet());

        // 批量查询这些用户的信息，并以 Map 形式缓存 (userId -> User)
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));

        // 提取所有涉及的空间 ID
        Set<Long> spaceIdSet = pictureList.stream()
                .map(Picture::getSpaceId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        // 批量查询空间信息（使用三元运算符保证变量是 effectively final）
        Map<Long, Space> spaceIdSpaceMap = CollUtil.isNotEmpty(spaceIdSet) ?
                spaceService.listByIds(spaceIdSet).stream().collect(Collectors.toMap(Space::getId, s -> s)) :
                new HashMap<>();

        // 3. 填充信息
        // 遍历图片 VO 列表，从缓存的 Map 中取出对应的用户信息并填充
        pictureVOList.forEach(pictureVO -> {
            Long userId = pictureVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                // 获取该 userId 对应的用户列表（因为 groupBy 返回的是 List，取第一个即可）
                user = userIdUserListMap.get(userId).get(0);
            }
            // 设置脱敏后的用户信息
            pictureVO.setUserVO(userService.getUserVO(user));
            // 填充空间类型
            if (pictureVO.getSpaceId() != null && spaceIdSpaceMap.containsKey(pictureVO.getSpaceId())) {
                Space space = spaceIdSpaceMap.get(pictureVO.getSpaceId());
                pictureVO.setSpaceType(space.getSpaceType());
            }
        });

        // 将填充好数据的列表设置回分页对象
        pictureVOPage.setRecords(pictureVOList);
        return pictureVOPage;
    }

    /**
     * 图片数据校验方法
     * 用于更新和修改图片时的参数合法性检查
     *
     * @param picture 待校验的图片对象
     */
    @Override
    public void validPicture(Picture picture) {
        ThrowUtils.throwIf(picture == null, ErrorCode.PARAMS_ERROR);

        // 从对象中取值
        Long id = picture.getId();
        String url = picture.getUrl();
        String introduction = picture.getIntroduction();

        // 修改数据时，id 不能为空
        ThrowUtils.throwIf(ObjUtil.isNull(id), ErrorCode.PARAMS_ERROR, "id 不能为空");

        // URL 长度校验
        if (StrUtil.isNotBlank(url)) {
            ThrowUtils.throwIf(url.length() > 1024, ErrorCode.PARAMS_ERROR, "url 过长");
        }

        // 简介长度校验
        if (StrUtil.isNotBlank(introduction)) {
            ThrowUtils.throwIf(introduction.length() > 800, ErrorCode.PARAMS_ERROR, "简介过长");
        }

        // 这里可以根据需要补充更多校验规则，例如分类、标签格式等
    }

    @Override
    public void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser) {
        // 1. 校验参数
        Long id = pictureReviewRequest.getId();
        Integer reviewStatus = pictureReviewRequest.getReviewStatus();
        PictureReviewStatusEnum reviewStatusEnum = PictureReviewStatusEnum.getEnumByValue(reviewStatus);
        if (id == null || reviewStatusEnum == null ||
                PictureReviewStatusEnum.REVIEWING.equals(reviewStatusEnum)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 2. 判断图片是否存在
        Picture oldPicture = this.getById(id);
        if (oldPicture == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 3. 检查图片审核状态是否重复
        if (oldPicture.getReviewStatus().equals(reviewStatus)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "请勿重复审核");
        }
        // 4. 修改图片审核状态
        Picture updatePicture = new Picture();
        BeanUtil.copyProperties(pictureReviewRequest, updatePicture);
        // 5. 补充审核修改人的信息
        updatePicture.setReviewerId(loginUser.getId());
        updatePicture.setReviewTime(new Date());
        boolean result = this.updateById(updatePicture);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "更新数据失败");
        }
    }

    /*
     * 填充审核参数
     * */
    @Override
    public void fillReviewParams(Picture picture, User loginUser) {
        // 1. 判断用户是否为管理员
        if (userService.isAdmin(loginUser)) {
            // 管理员自动过审
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            picture.setReviewerId(loginUser.getId());
            picture.setReviewMessage("管理员自动过审");
            picture.setReviewTime(new Date());
        } else {
            // 非管理员,将图片的审核状态设置为审核中
            picture.setReviewStatus(PictureReviewStatusEnum.REVIEWING.getValue());
        }
    }

    /**
     * 批量抓取并上传图片
     *
     * @param requestDTO 批量上传请求参数
     * @param loginUser  当前登录的管理员用户
     * @return 成功上传的图片列表
     */
    @Override
    public List<PictureVO> uploadPictureByBatch(PictureUploadByBatchRequeset requestDTO, User loginUser) {
        // 1. 参数校验
        String searchText = requestDTO.getSearchText();
        Integer count = requestDTO.getCount();
        ThrowUtils.throwIf(StrUtil.isBlank(searchText), ErrorCode.PARAMS_ERROR, "搜索词不能为空");
        ThrowUtils.throwIf(count == null || count <= 0, ErrorCode.PARAMS_ERROR, "抓取数量必须大于 0");
        ThrowUtils.throwIf(count > 30, ErrorCode.PARAMS_ERROR, "最多只能抓取 30 张");

        log.info("[批量抓取] 开始执行，搜索词: {}, 抓取数量: {}, 操作人: {}", searchText, count, loginUser.getId());

        List<PictureVO> result = new ArrayList<>();
        String uploadPathPrefix = String.format("public/%s", loginUser.getId());

        // 2. 请求必应异步接口获取图片列表
        String fetchUrl = String.format("https://cn.bing.com/images/async?q=%s&mmsync=1", searchText);
        log.info("[批量抓取] 请求异步接口: {}", fetchUrl);

        Document document;
        try {
            // 模拟浏览器请求头，绕过基础反爬
            document = Jsoup.connect(fetchUrl)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Safari/537.36")
                    .header("Referer", "https://cn.bing.com/images")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9")
                    .ignoreContentType(true)
                    .timeout(10000)
                    .get();
        } catch (Exception e) {
            log.error("[批量抓取] 获取页面失败: {}", e.getMessage());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取页面失败，请检查网络或稍后重试");
        }

        // 3. 解析页面，定位图片容器并提取图片元素
        Element div = document.getElementsByClass("dgControl").first();
        if (ObjUtil.isNull(div)) {
            log.warn("[批量抓取] 未找到 dgControl 容器，可能触发反爬，页面标题: {}", document.title());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取元素失败，请重试");
        }

        Elements imgElementList = div.select("img.mimg");
        log.info("[批量抓取] 解析到 {} 个图片元素", imgElementList.size());

        int successCount = 0;
        int failCount = 0;
        Set<String> uniqueUrls = new HashSet<>();

        // 图片名称前缀处理
        String namePrefix = requestDTO.getNamePrefix();
        if (StrUtil.isBlank(namePrefix)) {
            namePrefix = searchText;
        }

        for (Element imgElement : imgElementList) {
            if (successCount >= count) {
                break;
            }

            String fileUrl = imgElement.attr("src");
            if (StrUtil.isBlank(fileUrl)) {
                continue;
            }

            // 4. 清理URL参数，过滤无效地址并去重
            int questionMarkIndex = fileUrl.indexOf("?");
            if (questionMarkIndex > -1) {
                fileUrl = fileUrl.substring(0, questionMarkIndex);
            }

            uniqueUrls.add(fileUrl);

            // 5. 上传到COS并入库
            try {
                log.info("[批量抓取] 正在上传 ({}/{}): {}", successCount + 1, count, fileUrl);
                UploadPictureResult uploadResult = urlPictureUpload.uploadPicture(fileUrl, uploadPathPrefix);

                // 构造图片名称：前缀 + 序号连续递增
                String picName = namePrefix + (successCount + 1);

                Picture picture = new Picture();
                picture.setUrl(uploadResult.getUrl());
                picture.setName(picName);
                picture.setPicSize(uploadResult.getPicSize());
                picture.setPicWidth(uploadResult.getPicWidth());
                picture.setPicHeight(uploadResult.getPicHeight());
                picture.setPicScale(uploadResult.getPicScale());
                picture.setPicFormat(uploadResult.getPicFormat());
                picture.setUserId(loginUser.getId());
                picture.setIntroduction("批量抓取：" + searchText);

                // 设置审核状态
                fillReviewParams(picture, loginUser);

                if (this.saveOrUpdate(picture)) {
                    log.info("[批量抓取] 成功，ID: {}", picture.getId());
                    result.add(PictureVO.objToVo(picture));
                    successCount++;

                    // 适当延迟，降低请求频率
                    Thread.sleep(500);
                }
            } catch (Exception e) {
                log.error("[批量抓取] 失败，跳过: {}, 原因: {}", fileUrl, e.getMessage());
                failCount++;
            }
        }

        log.info("[批量抓取] 完成，成功: {}, 失败: {}", successCount, failCount);
        return result;
    }

    /**
     * 校验用户对图片的操作权限
     * 根据图片所属空间类型判断权限：
     * - 公共图片：本人或管理员可操作
     * - 私有空间图片：空间管理员（创建者）可操作
     *
     * @param picture   图片对象
     * @param loginUser 当前登录用户
     */
    public void checkPictureAuth(Picture picture, User loginUser) {
        Long spaceId = picture.getSpaceId();
        // 根据公共图片和私有图片分别判断权限
        if (spaceId == null) {
            // 公共图片：本人或管理员可操作
            if (!picture.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
        } else {
            Space space = spaceService.getById(spaceId);
            if (space == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            }
            // 私有空间图片：空间管理员（创建者）可操作
            if (!space.getUserId().equals(loginUser.getId())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无空间操作权限");
            }
        }
    }

    /**
     * 上传图片（包含参数兼容和标签统计）
     * 封装了参数解析和标签统计逻辑，Controller 层直接调用
     */
    @Override
    public PictureVO uploadPictureWithStats(MultipartFile multipartFile,
                                            PictureUploadRequest pictureUploadRequest,
                                            String tagsStr,
                                            String category,
                                            User loginUser) {
        // 1. 兼容两种传参方式：如果pictureUploadRequest为null，尝试从独立参数获取
        if (pictureUploadRequest == null && (StrUtil.isNotBlank(tagsStr) || StrUtil.isNotBlank(category))) {
            pictureUploadRequest = new PictureUploadRequest();

            // 解析tags（可能是JSON字符串 ["tag1","tag2"] 或逗号分隔 tag1,tag2）
            if (StrUtil.isNotBlank(tagsStr)) {
                try {
                    List<String> tags = cn.hutool.json.JSONUtil.toList(tagsStr, String.class);
                    pictureUploadRequest.setTags(tags);
                    log.info("[标签统计] 解析tags: {}", tags);
                } catch (Exception e) {
                    // 如果不是JSON格式，尝试逗号分隔
                    List<String> tags = java.util.Arrays.asList(tagsStr.split(","));
                    pictureUploadRequest.setTags(tags);
                    log.info("[标签统计] 逗号分隔解析tags: {}", tags);
                }
            }

            pictureUploadRequest.setCategory(category);
            log.info("[标签统计] 从独立参数构建pictureUploadRequest");
        }

        // 2. 调用基础上传方法
        PictureVO pictureVO = this.uploadPicture(multipartFile, pictureUploadRequest, loginUser);

        // 3. 统计标签和分类使用次数（上传成功后）
        if (pictureUploadRequest != null && pictureUploadRequest.getTags() != null) {
            log.info("[标签统计] 开始统计标签使用次数，tags: {}", pictureUploadRequest.getTags());
            for (String tag : pictureUploadRequest.getTags()) {
                log.info("[标签统计] 增加标签 '{}' 使用次数", tag);
                tagService.increaseUseCount(tag);
            }
        }
        if (pictureUploadRequest != null && pictureUploadRequest.getCategory() != null) {
            log.info("[标签统计] 增加分类 '{}' 使用次数", pictureUploadRequest.getCategory());
            categoryService.increaseUseCount(pictureUploadRequest.getCategory());
        }

        return pictureVO;
    }

    /**
     * 应用 AI 识别结果（包含标签统计）
     */
    @Override
    public void applyAiResultWithStats(Long pictureId,
                                       AiRecognizePictureResult aiResult,
                                       User loginUser) {
        // 1. 查询图片信息
        Picture picture = this.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");

        // 2. 权限校验
        // 已经改为Sa-Token权限控制
//        this.checkPictureAuth(picture, loginUser);

        // 3. 更新图片信息
        Picture updatePicture = new Picture();
        updatePicture.setId(pictureId);
        updatePicture.setIntroduction(aiResult.getIntroduction());
        updatePicture.setCategory(aiResult.getCategory());

        // 将标签列表转换为JSON字符串
        if (aiResult.getTags() != null && !aiResult.getTags().isEmpty()) {
            updatePicture.setTags(cn.hutool.json.JSONUtil.toJsonStr(aiResult.getTags()));
        }

        updatePicture.setEditTime(new java.util.Date());

        boolean result = this.updateById(updatePicture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "更新失败");

        // 4. 统计标签和分类使用次数
        if (aiResult.getTags() != null) {
            for (String tag : aiResult.getTags()) {
                tagService.increaseUseCount(tag);
            }
        }
        if (aiResult.getCategory() != null) {
            categoryService.increaseUseCount(aiResult.getCategory());
        }
    }

    /**
     * 校验分页查询的空间权限并设置查询条件
     */
    @Override
    public void checkPageQueryAuth(PictureQueryRequest pictureQueryRequest, User loginUser) {
        Long spaceId = pictureQueryRequest.getSpaceId();
        // 公开图库
        if (spaceId == null) {
            // 普通用户默认只能查看已过审的公开数据
            pictureQueryRequest.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            pictureQueryRequest.setNullSpaceId(true);
        } else {
            // 私有空间
            // 显式设置为 false，防止查询到公共图库数据
            pictureQueryRequest.setNullSpaceId(false);
            
            ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR, "请先登录");
            Space space = spaceService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            if (!loginUser.getId().equals(space.getUserId())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有空间权限");
            }
            // 私有空间：用户可以看到自己的所有图片（包括待审核）
            // 不设置 reviewStatus，查询所有审核状态的图片
        }
    }

    /**
     * 编辑图片（包含 DTO 转换、权限校验、审核参数）
     */
    @Override
    public void editPicture(PictureEditRequest pictureEditRequest,
                            User loginUser) {
        // 1. 将 DTO 转换为 Entity
        Picture picture = new Picture();
        BeanUtil.copyProperties(pictureEditRequest, picture);

        // 处理 tags：前端传来的 List 需要转为 JSON 字符串存入数据库
        if (pictureEditRequest.getTags() != null) {
            picture.setTags(cn.hutool.json.JSONUtil.toJsonStr(pictureEditRequest.getTags()));
        }

        // 设置编辑时间
        picture.setEditTime(new Date());

        // 2. 数据校验
        this.validPicture(picture);

        // 3. 查询旧图片并校验权限
        long id = pictureEditRequest.getId();
        Picture oldPicture = this.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        // 已经改为Sa-Token权限控制
//        this.checkPictureAuth(oldPicture, loginUser);

        // 4. 补充审核参数
        this.fillReviewParams(picture, loginUser);

        // 5. 操作数据库
        boolean result = this.updateById(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    /**
     * 更新图片（包含 DTO 转换、权限校验、审核参数）
     */
    @Override
    public void updatePicture(PictureUpdateRequest pictureUpdateRequest,
                              User loginUser) {
        // 1. 将实体类和DTO进行转换
        Picture picture = new Picture();
        BeanUtil.copyProperties(pictureUpdateRequest, picture);
        // 将标签List转换为JSON字符串
        picture.setTags(cn.hutool.json.JSONUtil.toJsonStr(pictureUpdateRequest.getTags()));

        // 2. 数据校验
        this.validPicture(picture);

        // 3. 查询旧图片并校验权限
        Picture oldPicture = this.getById(pictureUpdateRequest.getId());
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        // 已经改为Sa-Token权限控制
//        this.checkPictureAuth(oldPicture, loginUser);

        // 4. 补充审核参数
        this.fillReviewParams(picture, loginUser);

        // 5. 操作数据库
        boolean result = this.updateById(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
    }

    /*
    * 扩图服务
    * */
    @Override
    public CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest pictureOutPaintingTaskRequest, User loginUser) {
        // 获取图片信息
        Long pictureId = pictureOutPaintingTaskRequest.getId();
        Picture picture = this.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        Space space = spaceService.getById(picture.getSpaceId());
        // 已经改为Sa-Token权限控制
//        checkPictureAuth(picture, loginUser);
        // 构造请求参数
        CreateOutPaintingTaskRequest taskRequest = new CreateOutPaintingTaskRequest();
        CreateOutPaintingTaskRequest.Input input = new CreateOutPaintingTaskRequest.Input();
        // 兼容 WebP 格式，防止阿里云 AI 报错
        String imageUrl = ImageFormatConverter.convertIfWebp(picture.getUrl());
        input.setImageUrl(imageUrl);
        taskRequest.setInput(input);
        BeanUtil.copyProperties(pictureOutPaintingTaskRequest, taskRequest);
        // 创建任务
        return aliYunAiApi.createOutPaintingTask(taskRequest);
    }

    /**
     * 根据颜色搜索图片
     *
     * @param spaceId    空间 ID
     * @param picColor   颜色代码
     * @param loginUser  当前登录用户
     * @return 图片列表
     */
    @Override
    public List<PictureVO> searchPictureByColor(Long spaceId, String picColor, User loginUser) {
        // 1. 权限校验
        if (spaceId != null) {
            ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR, "请先登录");
            Space space = spaceService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            if (!loginUser.getId().equals(space.getUserId())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有空间权限");
            }
        }

        // 2. 构建查询条件
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        if (spaceId != null) {
            queryWrapper.eq("spaceId", spaceId);
        } else {
            // 公共图库，只查询已过审的
            queryWrapper.isNull("spaceId");
            queryWrapper.eq("reviewStatus", PictureReviewStatusEnum.PASS.getValue());
        }

        // 3. 查询图片列表
        List<Picture> pictureList = this.list(queryWrapper);
        if (CollUtil.isEmpty(pictureList)) {
            return new ArrayList<>();
        }

        // 4. 计算颜色相似度并筛选
        List<PictureVO> result = new ArrayList<>();
        for (Picture picture : pictureList) {
            if (StrUtil.isNotBlank(picture.getPicColor())) {
                double similarity = ColorSimilarUtils.calculateSimilarity(picture.getPicColor(), picColor);
                if (similarity >= 0.7) { // 相似度阈值
                    result.add(PictureVO.objToVo(picture));
                }
            }
        }

        return result;
    }

    /**
     * 刷新历史数据，为所有图片添加主色调
     *
     * @param spaceId    空间 ID
     * @param loginUser  当前登录用户
     * @return 更新的图片数量
     */
    @Override
    public int refreshPictureColor(Long spaceId, User loginUser) {
        // 1. 权限校验
        if (spaceId != null) {
            ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR, "请先登录");
            Space space = spaceService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
//            if (!loginUser.getId().equals(space.getUserId())) {
//                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有空间权限");
//            }
        }

        // 2. 构建查询条件
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        if (spaceId != null) {
            queryWrapper.eq("spaceId", spaceId);
        } else {
            // 公共图库，只处理已过审的
            queryWrapper.isNull("spaceId");
            queryWrapper.eq("reviewStatus", PictureReviewStatusEnum.PASS.getValue());
        }

        // 3. 查询图片列表
        List<Picture> pictureList = this.list(queryWrapper);
        if (CollUtil.isEmpty(pictureList)) {
            return 0;
        }

        // 4. 批量更新图片主色调
        int updatedCount = 0;
        for (Picture picture : pictureList) {
            // 调用腾讯云 COS 接口提取图片主色调
            try {
                // 调用腾讯云 COS 接口提取图片主色调
                String mainColor = cosManager.getPictureColor(picture.getUrl());
                if (StrUtil.isNotBlank(mainColor)) {
                    picture.setPicColor(mainColor);
                    picture.setEditTime(new Date());
                    if (this.updateById(picture)) {
                        updatedCount++;
                    }
            } else {
                log.warn("未获取到图片主色调，图片ID: {}, URL: {}", picture.getId(), picture.getUrl());
            }
            } catch (Exception e) {
                log.error("更新图片主色调失败，图片ID: {}", picture.getId(), e);
            }
        }

        return updatedCount;
    }

    /*
     * 批量编辑图片
     * */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser) {
        // 1. 校验参数
        List<Long> pictureIds = pictureEditByBatchRequest.getPictureIdList();
        String category = pictureEditByBatchRequest.getCategory();
        List<String> tags = pictureEditByBatchRequest.getTags();


        ThrowUtils.throwIf(CollUtil.isEmpty(pictureIds), ErrorCode.PARAMS_ERROR, "图片ID列表不能为空");

        // 2. 查询图片列表并校验权限
        List<Picture> pictureList = this.listByIds(pictureIds);
        ThrowUtils.throwIf(CollUtil.isEmpty(pictureList), ErrorCode.NOT_FOUND_ERROR, "图片不存在");

//        for (Picture picture : pictureList) {
//            // 已经改为Sa-Token权限控制
//            this.checkPictureAuth(picture, loginUser);
//        }

        // 3. 批量更新图片
        int updatedCount = 0;
        for (Picture picture : pictureList) {
            if (StrUtil.isNotBlank(category)) {
                picture.setCategory(category);
            }
            if (CollUtil.isNotEmpty(tags)) {
                picture.setTags(cn.hutool.json.JSONUtil.toJsonStr(tags));
            }
            picture.setEditTime(new Date());
            this.fillReviewParams(picture, loginUser);
            if (this.updateById(picture)) {
                updatedCount++;
            }
        }

        ThrowUtils.throwIf(updatedCount == 0, ErrorCode.OPERATION_ERROR, "批量编辑失败");
    }
}




