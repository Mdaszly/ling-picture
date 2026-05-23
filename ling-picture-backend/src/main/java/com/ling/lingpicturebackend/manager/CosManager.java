package com.ling.lingpicturebackend.manager;

import cn.hutool.core.io.FileUtil;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.GetObjectRequest;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.PicOperations;
import com.ling.lingpicturebackend.config.CosClientConfig;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * COS 对象存储管理器
 * 用于封装腾讯云 COS 的常用操作，如文件上传、下载、删除等
 */
@Component
public class CosManager {

    @Resource
    private CosClientConfig cosClientConfig;

    @Resource
    private COSClient cosClient;

    /**
     * 上传对象到 COS
     *
     * @param key  文件在 COS 中的唯一标识（相当于文件路径+文件名）
     *             例如：avatars/user1/avatar.jpg
     * @param file 要上传的本地文件
     * @return PutObjectResult 上传结果，包含 ETag、版本信息等
     */
    public PutObjectResult putObject(String key, File file) {
        // 创建上传请求
        // 参数说明：
        // 1. bucket 名称：从配置中获取
        // 2. key：文件在 COS 中的唯一键（路径+文件名）
        // 3. file：要上传的本地文件
        PutObjectRequest putObjectRequest = new PutObjectRequest(
                cosClientConfig.getBucket(),
                key,
                file
        );

        // 执行上传操作并返回结果
        return cosClient.putObject(putObjectRequest);
    }

    /*
     *
     * 下载对象
     * @param key  文件在 COS 中的唯一标识（相当于文件路径+文件名）
     * */
    public COSObject getObject(String key) {
        // 创建下载请求
        // 参数说明：
        // 1. bucket 名称：从配置中获取
        // 2. key：文件在 COS 中的唯一键（路径+文件名）
        GetObjectRequest getObjectRequest = new GetObjectRequest(cosClientConfig.getBucket(), key);
        return cosClient.getObject(getObjectRequest);
    }

    /**
     * 上传对象（附带图片信息解析）
     * 利用腾讯云"数据万象"服务，在上传图片时自动获取图片的宽高、格式、大小等元数据
     *
     * @param key  文件在 COS 中的唯一标识（路径+文件名）
     * @param file 要上传的本地文件
     * @return PutObjectResult 上传结果，包含 ETag 和图片基本信息
     */
    public PutObjectResult putPictureObject(String key, File file) {
        // 1. 创建基础上传请求
        // 参数：bucket 名称、文件 key、本地文件对象
        PutObjectRequest putObjectRequest = new PutObjectRequest(
                cosClientConfig.getBucket(),
                key,
                file
        );

        // 2. 对图片进行处理（获取基本信息也被视为一种处理）
        // PicOperations 是腾讯云 COS SDK 提供的图片处理配置类
        PicOperations picOperations = new PicOperations();

        // 扩展：对图片进行压缩处理（转成webp） 
        // 3. 设置返回原图信息
        // setIsPicInfo(1) 表示：上传完成后，COS 会返回图片的元数据
        // 包括：图片格式、宽高、文件大小、颜色空间等
        picOperations.setIsPicInfo(1);
        List<PicOperations.Rule> rules = new ArrayList<>();
        
        // 图片压缩
        String webpKey = FileUtil.mainName(key) + ".webp";
        PicOperations.Rule compressRule = new PicOperations.Rule();
        compressRule.setRule("imageMogr2/format/webp");
        compressRule.setFileId(webpKey);
        compressRule.setBucket(cosClientConfig.getBucket());
        rules.add(compressRule);
        
        // 缩略图处理
        PicOperations.Rule thumbnailRule = new PicOperations.Rule();
        thumbnailRule.setBucket(cosClientConfig.getBucket());
        String thumbnailKey = FileUtil.mainName(key) + "_thumbnail." + FileUtil.getSuffix(key);
        thumbnailRule.setFileId(thumbnailKey);
        // 缩放规则：/thumbnail/128x128>（如果大于原图宽高，则不处理）
        thumbnailRule.setRule(String.format("imageMogr2/thumbnail/%sx%s>", 128, 128));
        rules.add(thumbnailRule);
        
        // 构造处理参数
        picOperations.setRules(rules);

        // 4. 将图片处理参数附加到上传请求中
        putObjectRequest.setPicOperations(picOperations);
        // 5. 执行上传并返回结果
        return cosClient.putObject(putObjectRequest);
    }

    /**
     * 获取图片主色调
     * 利用腾讯云"数据万象"服务，通过 imageAve 接口获取图片主色调
     *
     * @param  urlOrKey 文件在 COS 中的唯一标识（路径+文件名）
     * @return 图片主色调，格式为 0xRRGGBB
     */
    public String getPictureColor(String urlOrKey) {
        // 判断传入的是完整URL还是仅Key
        String requestUrl;
        if (urlOrKey.startsWith("http")) {
            // 完整URL，直接追加 imageAve 参数
            requestUrl = urlOrKey + (urlOrKey.contains("?") ? "&imageAve" : "?imageAve");
        } else {
            // 仅Key，拼接COS访问URL
            requestUrl = String.format("https://%s.cos.%s.myqcloud.com/%s?imageAve",
                    cosClientConfig.getBucket(),
                    cosClientConfig.getRegion(),
                    urlOrKey);
        }

        try {
            // 发送 HTTP GET 请求
            java.net.URL urlObj = new java.net.URL(requestUrl);
            java.net.HttpURLConnection connection = (java.net.HttpURLConnection) urlObj.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);

            // 读取响应
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(connection.getInputStream(), "UTF-8"));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            // 解析 JSON 响应，提取RGB颜色值
            cn.hutool.json.JSONObject jsonObject = cn.hutool.json.JSONUtil.parseObj(response.toString());
            return jsonObject.getStr("RGB");
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

}
