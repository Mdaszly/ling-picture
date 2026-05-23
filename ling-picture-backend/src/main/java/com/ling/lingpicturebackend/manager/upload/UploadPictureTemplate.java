package com.ling.lingpicturebackend.manager.upload;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.CIObject;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import com.qcloud.cos.model.ciModel.persistence.ProcessResults;
import com.ling.lingpicturebackend.config.CosClientConfig;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.manager.CosManager;
import com.ling.lingpicturebackend.model.file.UploadPictureResult;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.Date;
import java.util.List;
/*
* 图片上传模板
* */
@Slf4j
public abstract class UploadPictureTemplate {
    /*
     * cos配置
     * */
    @Resource
    private CosClientConfig cosClientConfig;
    /*
     * cos通用工具类
     * */
    @Resource
    private CosManager cosManager;

    /*
    * 处理输入源并生成本地临时文件
    * */
    protected abstract void processFile(Object inputSource, File file)throws Exception;

    /*
     * 获取原始文件名
     * */
    protected abstract String getOriginalFilename(Object inputSource);

    /*
     * 校验输入源(本地文件或URL)
     * */
    protected abstract void validPicture(Object inputSource);


    /*
     * 上传图片
     * @param multipartFile, uploadPathPrefix
     * @return UploadPictureResult
     *
     * */
    public UploadPictureResult uploadPicture(Object inputSource, String uploadPathPrefix) {
        // 1. 校验图片(大小（限制 2M）和格式（仅允许 jpg/png 等)
        validPicture(inputSource);
        // 2. 获取图片地址(时间戳 + uuid + 图片后缀 + 文件名 )
        String uuid = RandomUtil.randomString(16);
        String originalFilename = getOriginalFilename(inputSource);
        String uploadFilename = String.format("%s_%s.%s", DateUtil.formatDate(new Date()), uuid, FileUtil.getSuffix(originalFilename));
        // 拼接路径
        String uploadPath = String.format("%s/%s", uploadPathPrefix, uploadFilename);
        // 3. 中转上传：先将前端传来的文件流保存到本地临时文件，再调用 COS SDK 上传到云端
        File file = null;
        try {
            file = File.createTempFile(uploadPath, null);
            processFile(inputSource, file);

            // 上传并获取结果
            PutObjectResult putObjectResult = cosManager.putPictureObject(uploadPath, file);

            // ✅ 正确：从 putObjectResult 中获取压缩后的图片列表
            ProcessResults processResults = putObjectResult.getCiUploadResult().getProcessResults();
            List<CIObject> objectList = processResults.getObjectList();

            if (CollUtil.isNotEmpty(objectList)) {
                // ✅ 有压缩结果，使用压缩后的 webp 图片信息
                CIObject compressedCiObject = objectList.get(0);
                // ✅ 获取缩略图信息（缩略图默认等于压缩图）
//                CIObject thumbnailCiObject = objectList.size() > 1 ? objectList.get(1) : null;
                CIObject thumbnailCiObject = compressedCiObject;
                if (objectList.size() > 1) {
                    thumbnailCiObject = objectList.get(1);
                }
                return buildResult(originalFilename, compressedCiObject, thumbnailCiObject);  // 调用新方法
            }

            // ✅ 无压缩结果，使用原图信息
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            return buildResult(originalFilename, imageInfo, uploadPath, file);
        } catch (Exception e) {
            log.error("图片上传到对象存储失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        } finally {
            this.deleTempFile(file);
        }

    }



    /*
    * 封装返回结果
    * */
    private UploadPictureResult buildResult(String originalFilename, ImageInfo imageInfo, String uploadPath, File file){

        // 5. 返回结果(腾讯数据万象获取图片信息)
        UploadPictureResult uploadPictureResult = new UploadPictureResult();
        int picWidth = imageInfo.getWidth();
        int picHeight = imageInfo.getHeight();
        double picScale = NumberUtil.round(picWidth * 1.0 / picHeight, 2).doubleValue();
        uploadPictureResult.setUrl(cosClientConfig.getHost() + "/" + uploadPath);
        uploadPictureResult.setName(FileUtil.mainName(originalFilename));
        uploadPictureResult.setPicSize(FileUtil.size(file));
        uploadPictureResult.setPicWidth(picWidth);
        uploadPictureResult.setPicHeight(picHeight);
        uploadPictureResult.setPicScale(picScale);
        uploadPictureResult.setPicFormat(imageInfo.getFormat());
        return uploadPictureResult;
    }
    private UploadPictureResult buildResult(String originFilename, CIObject compressedCiObject, CIObject thumbnailCiObject) {
        UploadPictureResult uploadPictureResult = new UploadPictureResult();
        int picWidth = compressedCiObject.getWidth();
        int picHeight = compressedCiObject.getHeight();
        double picScale = NumberUtil.round(picWidth * 1.0 / picHeight, 2).doubleValue();
        uploadPictureResult.setName(FileUtil.mainName(originFilename));
        uploadPictureResult.setPicWidth(picWidth);
        uploadPictureResult.setPicHeight(picHeight);
        uploadPictureResult.setPicScale(picScale);
        uploadPictureResult.setPicFormat(compressedCiObject.getFormat());
        uploadPictureResult.setPicSize(compressedCiObject.getSize().longValue());
        
        // 设置压缩图地址
        String compressedUrl = cosClientConfig.getHost() + "/" + compressedCiObject.getKey();
        uploadPictureResult.setUrl(compressedUrl);
        
        // 设置缩略图地址：如果有缩略图则使用缩略图，否则使用压缩图
        if (thumbnailCiObject != null) {
            uploadPictureResult.setThumbnailUrl(cosClientConfig.getHost() + "/" + thumbnailCiObject.getKey());
        } else {
            // 没有生成缩略图时，缩略图等于压缩图
            uploadPictureResult.setThumbnailUrl(compressedUrl);
        }
        
        return uploadPictureResult;
    }
    /*
     * 删除临时文件
     * */

    private void deleTempFile(File file) {
        if (file == null) {
            return;
        }
        // 删除临时文件
        boolean deleteResult = file.delete();
        if (!deleteResult) {
            log.error("file delete error,filename={}", file.getAbsoluteFile());
        }
    }

    

}

