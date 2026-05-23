package com.ling.lingpicturebackend.api.aliyunai.model;

import cn.hutool.core.annotation.Alias;
import lombok.Data;

import java.io.Serializable;

@Data
public class CreateOutPaintingTaskResponse implements Serializable {
    /**
     * 请求ID
     */
    @Alias("request_id")
    private String requestId;

    /**
     * 表示任务的输出信息
     */
    private Output output;

    /**
     * 使用情况统计
     */
    private Usage usage;

    /**
     * 请求失败的错误码。请求成功时不会返回此参数。
     */
    private String code;

    /**
     * 请求失败的详细信息。请求成功时不会返回此参数。
     */
    private String message;

    /**
     * 输出结果对象
     */
    @Data
    public static class Output {
        /**
         * 任务ID
         */
        @Alias("task_id")
        private String taskId;

        /**
         * 任务状态
         * PENDING：任务排队中
         * RUNNING：任务处理中
         * SUCCEEDED：任务执行成功
         * FAILED：任务执行失败
         * CANCELED：任务已取消
         * UNKNOWN：任务不存在或状态未知
         */
        @Alias("task_status")
        private String taskStatus;

        /**
         * 任务提交时间
         */
        @Alias("submit_time")
        private String submitTime;

        /**
         * 任务调度时间
         */
        @Alias("scheduled_time")
        private String scheduledTime;

        /**
         * 任务完成时间
         */
        @Alias("end_time")
        private String endTime;

        /**
         * 输出图像URL地址
         */
        @Alias("output_image_url")
        private String outputImageUrl;

        /**
         * 任务结果统计
         */
        @Alias("task_metrics")
        private TaskMetrics taskMetrics;
    }

    /**
     * 任务结果统计
     */
    @Data
    public static class TaskMetrics {
        /**
         * 总的任务数
         */
        private Integer total;

        /**
         * 任务状态为成功的任务数
         */
        private Integer succeeded;

        /**
         * 任务状态为失败的任务数
         */
        private Integer failed;
    }

    /**
     * 使用情况统计
     */
    @Data
    public static class Usage {
        /**
         * 图像数量
         */
        @Alias("image_count")
        private Integer imageCount;
    }

    private static final long serialVersionUID = 1L;
}