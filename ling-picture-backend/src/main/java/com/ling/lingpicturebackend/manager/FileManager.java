package com.ling.lingpicturebackend.manager;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import com.ling.lingpicturebackend.config.CosClientConfig;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.model.file.UploadPictureResult;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
@Deprecated
public class FileManager {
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
     * 上传图片
     * @param multipartFile, uploadPathPrefix
     * @return UploadPictureResult
     *
     * */
    public UploadPictureResult uploadPicture(MultipartFile multipartFile, String uploadPathPrefix) {
        // 1. 校验图片(大小（限制 2M）和格式（仅允许 jpg/png 等)
        validPicture(multipartFile);
        // 2. 获取图片地址(时间戳 + uuid + 图片后缀 + 文件名 )
        String uuid = RandomUtil.randomString(16);
        String originalFilename = multipartFile.getOriginalFilename();
        String uploadFilename = String.format("%s_%s.%s", DateUtil.formatDate(new Date()), uuid, FileUtil.getSuffix(originalFilename));
        // 拼接路径
        String uploadPath = String.format("%s/%s", uploadPathPrefix, uploadFilename);
        // 3. 中转上传：先将前端传来的文件流保存到本地临时文件，再调用 COS SDK 上传到云端
        File file = null;
        try {
            // 创建临时文件
            file = File.createTempFile(uploadPath, null);
            // 将上传的文件保存到临时文件
            multipartFile.transferTo(file);
            // 上传文件
            PutObjectResult putObjectResult = cosManager.putPictureObject(uploadPath, file);
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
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
        } catch (Exception e) {
            log.error("图片上传到对象存储失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        }
        // 5. 删除临时文件
        finally {
            this.deleTempFile(file);
        }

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

    private void validPicture(MultipartFile multipartFile) {
        // 1. 校验文件大小
        ThrowUtils.throwIf(multipartFile == null, ErrorCode.PARAMS_ERROR, "上传文件为空");
        long fileSize = multipartFile.getSize();
        final long ONE_MB = 1024 * 1024;
        ThrowUtils.throwIf(fileSize > ONE_MB * 2, ErrorCode.PARAMS_ERROR, "上传文件不能超过 2 MB");
        // 2. 校验文件后缀(将支持后缀名封装进集合)
        String fileSuffix = FileUtil.getSuffix(multipartFile.getOriginalFilename());
        // 允许上传的文件后缀
        final List<String> ALLOW_SUFFIX_LIST = Arrays.asList("png", "jpg", "jpeg", "webp");
        ThrowUtils.throwIf(!ALLOW_SUFFIX_LIST.contains(fileSuffix), ErrorCode.PARAMS_ERROR, "上传文件格式错误");
    }
    /*
    * 校验图片(url上传图片)
    * */
    public UploadPictureResult uploadPictureByUrl(String fileUrl, String uploadPathPrefix) {
        // 1. 校验图片(大小（限制 2M）和格式（仅允许 jpg/png 等)
//        validPicture(multipartFile);
        validPicture(fileUrl);
        // 2. 获取图片地址(时间戳 + uuid + 图片后缀 + 文件名 )
        String uuid = RandomUtil.randomString(16);
//        String originalFilename = multipartFile.getOriginalFilename();
        String originalFilename = FileUtil.mainName(fileUrl);
        String uploadFilename = String.format("%s_%s.%s", DateUtil.formatDate(new Date()), uuid, FileUtil.getSuffix(originalFilename));
        // 拼接路径
        String uploadPath = String.format("%s/%s", uploadPathPrefix, uploadFilename);
        // 3. 中转上传：先将前端传来的文件流保存到本地临时文件，再调用 COS SDK 上传到云端
        File file = null;
        try {
            // 创建临时文件
            file = File.createTempFile(uploadPath, null);
            // 将上传的文件保存到临时文件
//            multipartFile.transferTo(file);
            HttpUtil.downloadFile(fileUrl, file);
            // 上传文件
            PutObjectResult putObjectResult = cosManager.putPictureObject(uploadPath, file);
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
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
        } catch (Exception e) {
            log.error("图片上传到对象存储失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        }
        // 5. 删除临时文件
        finally {
            this.deleTempFile(file);
        }

    }
    /*
    * 校验图片(url上传图片)
    * */
    private void validPicture(String fileUrl) {
        // 1. 判断URL是否为空
        ThrowUtils.throwIf(fileUrl == null, ErrorCode.PARAMS_ERROR, "文件地址不能为空");
        // 2. 校验URL格式
        try {
            new URL(fileUrl);  // 验证是否是合法的URL
        } catch (MalformedURLException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件地址格式错误");
        }
        // 3. 校验URL协议
        if (!fileUrl.startsWith("http://") && !fileUrl.startsWith("https://")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "仅支持HTTP或HTTPS协议");
        }
        // 4. 校验URL响应状态码(发送Head请求判断文件是否存在)
        // 自动资源管理：try-with-resources自动关闭资源
        // 建议加上 timeout，防止卡死
        try (HttpResponse response = HttpUtil.createRequest(Method.HEAD, fileUrl).execute()) {
            int status = response.getStatus();
            // 未正常返回，无需执行其他判断
            if (response.getStatus() != HttpStatus.HTTP_OK) {
                return;
            }
            // 响应正常，判断响应头是否包含Content-Type
            String contentType = response.header("Content-Type");
            if (StrUtil.isNotBlank(contentType)) {
                // 如果不为空，判断是否在允许的文件范围中
                final String[] ALLOW_CONTENT_TYPE_LIST = new String[]{"image/jpeg", "image/png", "image/gif", "image/webp"};
                if (!ArrayUtil.contains(ALLOW_CONTENT_TYPE_LIST, contentType)) {
                    throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件格式错误");
                }
            }
            // 5. 判断响应头是否包含Content-Length
            String contentLength = response.header("Content-Length");
            if (StrUtil.isNotBlank(contentLength)) {
                try {
                    long fileSize = Long.parseLong(contentLength);
                    final long ONE_MB = 1024 * 1024;
                    ThrowUtils.throwIf(fileSize > ONE_MB * 2, ErrorCode.PARAMS_ERROR, "上传文件不能超过 2 MB");
                } catch (NumberFormatException e) {
                    throw new BusinessException(ErrorCode.PARAMS_ERROR, "上传文件格式错误");
                }
            }
        }

    }
}

