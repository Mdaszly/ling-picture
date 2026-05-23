package com.ling.lingpicturebackend.utils;

import com.ling.lingpicturebackend.config.CosClientConfig;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.manager.CosManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;

/**
 * 文件上传工具类
 * 用于封装文件上传的通用逻辑
 */
@Slf4j
public class FileUploadUtil {

    /**
     * 上传文件到 COS
     *
     * @param multipartFile 前端上传的文件
     * @param cosManager    COS 管理器
     * @param cosClientConfig COS 客户端配置
     * @param directory     存储目录
     * @param prefix        临时文件前缀
     * @return 文件在 COS 中的完整访问 URL
     */
    public static String uploadFile(MultipartFile multipartFile, CosManager cosManager, CosClientConfig cosClientConfig, String directory, String prefix) {
        // 1. 校验文件
        if (multipartFile == null || multipartFile.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件为空");
        }

        // 2. 获取原始文件名和扩展名
        String originalFilename = multipartFile.getOriginalFilename();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));

        // 3. 生成唯一的文件名，避免冲突
        String filename = System.currentTimeMillis() + "_" + (int) (Math.random() * 10000) + suffix;

        // 4. 构造文件在 COS 中的存储路径
        String filepath = String.format("/%s/%s", directory, filename);

        // 5. 声明临时文件对象
        File file = null;

        try {
            // 6. 创建临时文件
            file = File.createTempFile(prefix, null);

            // 7. 将上传的文件内容写入临时文件
            multipartFile.transferTo(file);

            // 8. 调用 COS 管理器上传文件到对象存储
            cosManager.putObject(filepath, file);

            // 9. 构造完整的访问 URL
            String fullUrl = cosClientConfig.getHost() + filepath;

            // 10. 返回完整的访问 URL
            return fullUrl;

        } catch (Exception e) {
            // 11. 异常处理
            log.error("file upload error, filepath = " + filepath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");

        } finally {
            // 12. 清理临时文件（无论成功失败都要执行）
            if (file != null) {
                boolean delete = file.delete();
                if (!delete) {
                    log.error("file delete error, filepath = {}", filepath);
                }
            }
        }
    }

    /**
     * 上传图片到 COS（带图片处理）
     *
     * @param multipartFile 前端上传的文件
     * @param cosManager    COS 管理器
     * @param cosClientConfig COS 客户端配置
     * @param directory     存储目录
     * @return 文件在 COS 中的完整访问 URL
     */
    public static String uploadPicture(MultipartFile multipartFile, CosManager cosManager, CosClientConfig cosClientConfig, String directory) {
        // 1. 校验文件
        if (multipartFile == null || multipartFile.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件为空");
        }

        // 2. 获取原始文件名和扩展名
        String originalFilename = multipartFile.getOriginalFilename();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));

        // 3. 生成唯一的文件名，避免冲突
        String filename = System.currentTimeMillis() + "_" + (int) (Math.random() * 10000) + suffix;

        // 4. 构造文件在 COS 中的存储路径
        String filepath = String.format("/%s/%s", directory, filename);

        // 5. 声明临时文件对象
        File file = null;

        try {
            // 6. 创建临时文件
            file = File.createTempFile("picture", null);

            // 7. 将上传的文件内容写入临时文件
            multipartFile.transferTo(file);

            // 8. 调用 COS 管理器上传图片到对象存储（带图片处理）
            cosManager.putPictureObject(filepath, file);

            // 9. 构造完整的访问 URL
            String fullUrl = cosClientConfig.getHost() + filepath;

            // 10. 返回完整的访问 URL
            return fullUrl;

        } catch (Exception e) {
            // 11. 异常处理
            log.error("picture upload error, filepath = " + filepath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");

        } finally {
            // 12. 清理临时文件（无论成功失败都要执行）
            if (file != null) {
                boolean delete = file.delete();
                if (!delete) {
                    log.error("file delete error, filepath = {}", filepath);
                }
            }
        }
    }
}
