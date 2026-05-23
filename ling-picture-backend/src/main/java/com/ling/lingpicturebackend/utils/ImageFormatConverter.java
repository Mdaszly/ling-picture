package com.ling.lingpicturebackend.utils;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * 图片格式转换工具
 * 用于将以图搜图时的图片格式转换为支持的格式
 * 特别是将 webp 转换为 jpg，以兼容百度图片搜索
 */
@Slf4j
public class ImageFormatConverter {

    /**
     * 如果图片是 webp 格式，返回转换后的 jpg 格式 URL
     * 否则返回原 URL
     *
     * @param imageUrl 原始图片 URL
     * @return 转换后的图片 URL（如果是 webp 则转为 jpg，否则不变）
     */
    public static String convertIfWebp(String imageUrl) {
        if (StrUtil.isBlank(imageUrl)) {
            return imageUrl;
        }

        // 检查是否是 webp 格式
        if (!isWebpImage(imageUrl)) {
            return imageUrl;
        }

        log.info("[图片格式转换] 检测到 webp 格式，转换为 jpg: {}", imageUrl);

        // 方法1：将 URL 中的 .webp 替换为 .jpg，同时添加 COS 格式转换参数
        // 这样可以欺骗百度接口认为这是一个 jpg 文件
        String convertedUrl = imageUrl
                .replace(".webp?", ".jpg?")  // 替换带参数的情况
                .replace(".webp", ".jpg");   // 替换不带参数的情况
        
        // 添加 COS 图片处理参数，实际返回 jpg 格式
        if (convertedUrl.contains("?")) {
            convertedUrl += "&imageMogr2/format/jpg";
        } else {
            convertedUrl += "?imageMogr2/format/jpg";
        }
        
        log.info("[图片格式转换] 转换后 URL: {}", convertedUrl);
        return convertedUrl;
    }

    /**
     * 判断是否为 webp 格式图片
     *
     * @param imageUrl 图片 URL
     * @return true 如果是 webp 格式
     */
    private static boolean isWebpImage(String imageUrl) {
        // 去除 URL 参数，只检查路径部分
        String cleanUrl = imageUrl.split("\\?")[0];
        
        // 检查 URL 是否以 .webp 结尾（不区分大小写）
        return cleanUrl.toLowerCase().endsWith(".webp");
    }
}
