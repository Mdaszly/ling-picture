package com.ling.lingpicturebackend.api.aliyunai.model;

import cn.hutool.core.annotation.Alias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateOutPaintingTaskRequest implements Serializable {
    /**
     * 模型，例如 "image-out-painting"
     */
    private String model = "image-out-painting";

    /**
     * 输入图像信息
     */
    private Input input;

    /**
     * 图像处理参数
     */
    private Parameters parameters;

    @Data
    public static class Input {
        /**
         * 图像URL地址或者图像base64数据。URL 需为公网可访问的地址,并支持 HTTP 或 HTTPS 协议。
         * 图像限制:
         * 图像格式:JPG、JPEG、PNG、HEIF、WEBP。
         * 图像大小:不超过10MB。
         * 图像分辨率:不低于512×512像素且不超过4096×4096像素。
         * 图像单边长度范围:[512, 4096],单位像素。
         */
        @Alias("image_url")
        private String imageUrl;
    }

    @Data
    public static class Parameters {
        /**
         * 逆时针旋转角度。默认值为0,取值范围[0, 359],单位为度。
         */
        @Alias("angle")
        private Integer angle;
    
        /**
         * 图像宽高比。可选值有["","1:1", "3:4", "4:3", "9:16", "16:9"]。默认值为"",表示保持原图像宽高比。
         */
        @Alias("output_ratio")
        private String outputRatio;
    
        /**
         * 水平方向扩展比例。默认值为1.0,取值范围[1.0, 3.0]。
         */
        @Alias("x_scale")
        @JsonProperty("xScale")
        private Double xScale;
    
        /**
         * 垂直方向扩展比例。默认值为1.0,取值范围[1.0, 3.0]。
         */
        @Alias("y_scale")
        @JsonProperty("yScale")
        private Double yScale;
    
        /**
         * 左侧填充像素数。默认值为0,取值范围[0, 1000]。
         */
        @Alias("left_offset")
        private Integer leftOffset;
    
        /**
         * 右侧填充像素数。默认值为0,取值范围[0, 1000]。
         */
        @Alias("right_offset")
        private Integer rightOffset;
    
        /**
         * 顶部填充像素数。默认值为0,取值范围[0, 1000]。
         */
        @Alias("top_offset")
        private Integer topOffset;
    
        /**
         * 底部填充像素数。默认值为0,取值范围[0, 1000]。
         */
        @Alias("bottom_offset")
        private Integer bottomOffset;
    
        /**
         * 是否开启最高质量模式。默认值为false。
         */
        @Alias("best_quality")
        private Boolean bestQuality;
    
        /**
         * 是否限制图像大小。默认值为true。
         */
        @Alias("limit_image_size")
        private Boolean limitImageSize;
    }

    private static final long serialVersionUID = 1L;
}