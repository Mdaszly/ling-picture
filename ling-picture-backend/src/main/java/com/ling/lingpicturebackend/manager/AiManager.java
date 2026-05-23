package com.ling.lingpicturebackend.manager;

import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.ling.lingpicturebackend.config.AiConfig;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.model.file.AiRecognizePictureResult;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * AI管理器
 * 负责调用AI服务进行图片识别
 */
@Slf4j
@Component
public class AiManager {

    @Resource
    private AiConfig aiConfig;

    /**
     * 识别图片内容
     *
     * @param imageUrl 图片URL
     * @return AI识别结果
     */
    public AiRecognizePictureResult recognizePicture(String imageUrl) {
        // 检查是否启用AI服务
        if (!Boolean.TRUE.equals(aiConfig.getEnabled())) {
            log.warn("AI服务未启用");
            return null;
        }

        try {
            // 根据AI服务类型调用不同的接口
            String aiType = aiConfig.getType();
            
            if ("aliyun".equals(aiType)) {
                return recognizeByAliyun(imageUrl);
            } else if ("custom".equals(aiType)) {
                return recognizeByCustom(imageUrl);
            } else {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "不支持的AI服务类型");
            }
        } catch (Exception e) {
            log.error("AI图片识别失败，imageUrl: {}", imageUrl, e);
            return null;
        }
    }

    /**
     * 使用阿里云视觉API识别图片
     *
     * @param imageUrl 图片URL
     * @return AI识别结果
     */
    private AiRecognizePictureResult recognizeByAliyun(String imageUrl) {
        // 注意：这里需要配置阿里云AccessKey
        // 实际使用时需要引入阿里云SDK
        // 示例代码展示业务逻辑框架
        
        log.info("调用阿里云视觉API识别图片: {}", imageUrl);
        
        // 实际实现需要：
        // 1. 构建阿里云请求
        // 2. 调用图像标签识别API
        // 3. 解析返回结果
        // 4. 转换为AiRecognizePictureResult
        
        // 这里返回mock数据，实际使用时替换为真实API调用
        AiRecognizePictureResult result = new AiRecognizePictureResult();
        result.setIntroduction("AI生成的图片简介");
        result.setTags(List.of("标签1", "标签2", "标签3"));
        result.setCategory("分类");
        result.setConfidence(0.95);
        
        return result;
    }

    /**
     * 使用自定义AI服务识别图片
     *
     * @param imageUrl 图片URL
     * @return AI识别结果
     */
    private AiRecognizePictureResult recognizeByCustom(String imageUrl) {
        String apiUrl = aiConfig.getApiUrl();
        if (apiUrl == null || apiUrl.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "自定义AI服务URL未配置");
        }

        log.info("调用自定义AI服务识别图片: {}", imageUrl);

        // 构建请求参数
        JSONObject requestBody = new JSONObject();
        requestBody.set("imageUrl", imageUrl);

        // 发送HTTP请求
        String response = HttpRequest.post(apiUrl)
                .body(requestBody.toString())
                .timeout(10000)
                .execute()
                .body();

        // 解析响应
        JSONObject jsonResponse = JSONUtil.parseObj(response);
        
        if (!jsonResponse.getBool("success", false)) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI识别失败");
        }

        // 转换为结果对象
        AiRecognizePictureResult result = new AiRecognizePictureResult();
        JSONObject data = jsonResponse.getJSONObject("data");
        result.setIntroduction(data.getStr("introduction"));
        result.setTags(data.getBeanList("tags", String.class));
        result.setCategory(data.getStr("category"));
        result.setConfidence(data.getDouble("confidence"));

        return result;
    }

    /**
     * 生成图片简介
     *
     * @param imageUrl 图片URL
     * @return 生成的简介
     */
    public String generateIntroduction(String imageUrl) {
        AiRecognizePictureResult result = recognizePicture(imageUrl);
        return result != null ? result.getIntroduction() : null;
    }

    /**
     * 识别图片标签
     *
     * @param imageUrl 图片URL
     * @return 标签列表
     */
    public List<String> recognizeTags(String imageUrl) {
        AiRecognizePictureResult result = recognizePicture(imageUrl);
        return result != null ? result.getTags() : new ArrayList<>();
    }

    /**
     * 识别图片分类
     *
     * @param imageUrl 图片URL
     * @return 分类
     */
    public String recognizeCategory(String imageUrl) {
        AiRecognizePictureResult result = recognizePicture(imageUrl);
        return result != null ? result.getCategory() : null;
    }
}
