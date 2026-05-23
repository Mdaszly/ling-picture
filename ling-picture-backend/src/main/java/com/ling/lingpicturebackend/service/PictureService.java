package com.ling.lingpicturebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ling.lingpicturebackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.ling.lingpicturebackend.model.dto.picture.*;
import com.ling.lingpicturebackend.model.file.AiRecognizePictureResult;
import com.ling.lingpicturebackend.model.entits.Picture;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.vo.PictureVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * @author a1620
 * @description 针对表【picture(图片)】的数据库操作Service
 * @createDate 2026-04-05 18:04:06
 */
public interface PictureService extends IService<Picture> {
    /*
     * 上传图片
     * @param multipartFile  文件
     * @param pictureUploadRequest  上传图片参数
     * @param loginUser  当前登录用户
     * */
    PictureVO uploadPicture(Object inputSource,
                            PictureUploadRequest pictureUploadRequest,
                            User loginUser);


    /*
     * 将查询请求转为QueryWrapper对象
     * @param pictureQueryRequest  查询条件
     * */
    QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest);

    PictureVO getPictureVO(Picture picture, HttpServletRequest request);

    Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request);


    void validPicture(Picture picture);

    /**
     * @param pictureReviewRequest
     * @param loginUser
     */
    void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser);

    void fillReviewParams(Picture picture, User loginUser);

    void checkPictureAuth(Picture picture, User loginUser);

    /**
     * 批量抓取并上传图片
     *
     * @param requestDTO 批量上传请求参数
     * @param loginUser  当前登录的管理员用户
     * @return 成功上传的图片列表
     */
    List<PictureVO> uploadPictureByBatch(PictureUploadByBatchRequeset requestDTO, User loginUser);

    /**
     * 上传图片（包含参数兼容和标签统计）
     * 封装了参数解析和标签统计逻辑，Controller 层直接调用
     *
     * @param multipartFile   文件对象
     * @param pictureUploadRequest 上传请求参数
     * @param tagsStr         标签字符串（兼容独立参数）
     * @param category        分类（兼容独立参数）
     * @param loginUser       当前登录用户
     * @return 图片 VO
     */
    PictureVO uploadPictureWithStats(MultipartFile multipartFile,
                                     PictureUploadRequest pictureUploadRequest,
                                     String tagsStr,
                                     String category,
                                     User loginUser);

    /**
     * 应用 AI 识别结果（包含标签统计）
     *
     * @param pictureId 图片 ID
     * @param aiResult  AI 识别结果
     * @param loginUser 当前登录用户
     */
    void applyAiResultWithStats(Long pictureId,
                                AiRecognizePictureResult aiResult,
                                User loginUser);

    /**
     * 校验分页查询的空间权限并设置查询条件
     * 封装空间权限校验逻辑，自动设置 reviewStatus 和 nullSpaceId
     *
     * @param pictureQueryRequest 查询请求
     * @param loginUser           当前登录用户（私有空间时必须传入）
     */
    void checkPageQueryAuth(PictureQueryRequest pictureQueryRequest, User loginUser);

    /**
     * 编辑图片（包含 DTO 转换、权限校验、审核参数）
     *
     * @param pictureEditRequest 编辑请求
     * @param loginUser          当前登录用户
     */
    void editPicture(PictureEditRequest pictureEditRequest,
                     User loginUser);

    /**
     * 更新图片（包含 DTO 转换、权限校验、审核参数）
     *
     * @param pictureUpdateRequest 更新请求
     * @param loginUser            当前登录用户
     */
    void updatePicture(PictureUpdateRequest pictureUpdateRequest,
                       User loginUser);

    /**
     * 根据颜色搜索图片
     *
     * @param spaceId    空间 ID
     * @param picColor   颜色代码
     * @param loginUser  当前登录用户
     * @return 图片列表
     */
    List<PictureVO> searchPictureByColor(Long spaceId, String picColor, User loginUser);

    /**
     * 刷新历史数据，为所有图片添加主色调
     *
     * @param spaceId    空间 ID
     * @param loginUser  当前登录用户
     * @return 更新的图片数量
     */
    int refreshPictureColor(Long spaceId, User loginUser);

    /*
     * 批量编辑图片
     * */
    @Transactional(rollbackFor = Exception.class)
    void editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser);

    /*
    * 扩图服务
    * */
    CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest pictureOutPaintingTaskRequest, User loginUser);
}
