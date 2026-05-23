package com.ling.lingpicturebackend.controller;

import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.COSObjectInputStream;
import com.qcloud.cos.utils.IOUtils;
import com.ling.lingpicturebackend.annotation.AuthCheck;
import com.ling.lingpicturebackend.common.BaseResponse;
import com.ling.lingpicturebackend.common.ResultUtils;
import com.ling.lingpicturebackend.config.CosClientConfig;
import com.ling.lingpicturebackend.constant.UserConstant;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.manager.CosManager;
import com.ling.lingpicturebackend.utils.FileUploadUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Slf4j
@RestController
public class FileController {

    @Resource
    private CosManager cosManager;

    @Resource
    private CosClientConfig cosClientConfig;

    /**
     * 测试文件上传接口
     *
     * @param multipartFile 前端上传的文件
     * @return 文件在 COS 中的存储路径
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)  // 限制只有管理员可以上传文件，防止恶意上传
    @PostMapping("/test/upload")
    public BaseResponse<String> testUploadFile(@RequestPart("file") MultipartFile multipartFile) {
        // 使用工具类上传文件
        String filepath = FileUploadUtil.uploadFile(multipartFile, cosManager, cosClientConfig, "test", "test");
        return ResultUtils.success(filepath);
    }

    /**
     * 测试文件下载接口
     *
     * @param filepath 文件路径（COS 中的 Key）
     * @param response HTTP 响应对象，用于直接向客户端写入文件流
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE) // 同样限制只有管理员可下载
    @GetMapping("/test/download/")
    public void testDownloadFile(String filepath, HttpServletResponse response) throws IOException {
        // 定义 COS 对象输入流，初始化为 null
        COSObjectInputStream cosObjectInput = null;

        try {
            // 1. 调用 CosManager 获取 COS 对象
            // 注意：这里的 getObject 方法需要你自行在 CosManager 中封装，
            // 通常逻辑是 cosClient.getObject(new GetObjectRequest(bucket, filepath))
            COSObject cosObject = cosManager.getObject(filepath);

            // 2. 获取对象的内容流
            cosObjectInput = cosObject.getObjectContent();

            // 3. 处理下载到的流
            // 使用工具类（如 Hutool 的 IoUtil 或 Apache Commons IO）将输入流转换为字节数组
            byte[] bytes = IOUtils.toByteArray(cosObjectInput);

            // 4. 设置响应头
            // 告诉浏览器返回的是二进制流文件，而不是 HTML 或 JSON
            response.setContentType("application/octet-stream;charset=UTF-8");

            // 设置 Content-Disposition：
            // attachment 表示作为附件下载（弹出保存框）
            // inline 表示尝试在浏览器中直接预览
            // filename= 指定下载后的文件名
            response.setHeader("Content-Disposition", "attachment; filename=" + filepath);

            // 5. 写入响应
            // 将字节数组写入 HttpServletResponse 的输出流
            response.getOutputStream().write(bytes);

            // 强制刷新缓冲区，确保数据发送给客户端
            response.getOutputStream().flush();

        } catch (Exception e) {
            // 异常处理
            log.error("file download error, filepath = " + filepath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "下载失败");

        } finally {
            // 6. 资源清理
            // 无论成功失败，都要关闭输入流，防止连接泄漏
            if (cosObjectInput != null) {
                try {
                    cosObjectInput.close();
                } catch (IOException e) {
                    log.error("close cosObjectInput error", e);
                }
            }
        }
    }

    /**
     * 上传用户头像接口
     *
     * @param multipartFile 前端上传的文件
     * @return 文件在 COS 中的存储路径
     */
    @PostMapping("/user/avatar/upload")
    @Operation(summary = "上传用户头像", description = "上传用户头像到COS对象存储")
    public BaseResponse<String> uploadUserAvatar(@RequestPart("file") MultipartFile multipartFile, HttpServletRequest request) {
        // 使用工具类上传文件
        String filepath = FileUploadUtil.uploadFile(multipartFile, cosManager, cosClientConfig, "userAvatar", "avatar");
        return ResultUtils.success(filepath);
    }

}


