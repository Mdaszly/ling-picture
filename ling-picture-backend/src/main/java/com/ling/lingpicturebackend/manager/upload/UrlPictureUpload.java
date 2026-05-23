package com.ling.lingpicturebackend.manager.upload;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import org.springframework.stereotype.Service;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;

@Service
public class UrlPictureUpload extends UploadPictureTemplate {
    @Override
    protected void processFile(Object inputSource, File file) throws Exception {
        String fileUrl = (String) inputSource;
        // 下载文件到本地临时文件
        HttpUtil.downloadFile(fileUrl, file);
    }

    @Override
    protected String getOriginalFilename(Object inputSource) {
        String fileUrl = (String) inputSource;
        // 从url中获取文件名
        return FileUtil.mainName(fileUrl);
    }

    @Override
    protected void validPicture(Object inputSource) {
        String fileUrl = (String) inputSource;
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
