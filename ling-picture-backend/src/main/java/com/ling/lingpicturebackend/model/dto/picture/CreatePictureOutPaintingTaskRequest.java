package com.ling.lingpicturebackend.model.dto.picture;

import com.ling.lingpicturebackend.api.aliyunai.model.CreateOutPaintingTaskRequest;
import lombok.Data;

import java.io.Serializable;

@Data
public class CreatePictureOutPaintingTaskRequest implements Serializable {
    /*
    * 图片id
    * */
    private Long id;

    /*
    * 扩图参数
    * */
    private CreateOutPaintingTaskRequest.Parameters parameters;

    private static final long serialVersionUID = 1L;
}
