package com.ling.lingpicturebackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ling.lingpicturebackend.model.dto.space.analyze.*;
import com.ling.lingpicturebackend.model.vo.analyze.*;
import com.ling.lingpicturebackend.model.entits.Picture;
import com.ling.lingpicturebackend.model.entits.Space;
import com.ling.lingpicturebackend.model.entits.User;

import java.util.List;

public interface SpaceAnalyzeService extends IService<Picture> {

    /**
    * 获取空间使用分析数据
    *
    * */
    SpaceUsageAnalyzeResponse getSpaceUsageAnalyze(SpaceUsageAnalyzeRequest spaceUsageAnalyzeRequest, User loginUser);

    /**
    * 分析空间图片分类
    *
    * */
    List<SpaceCategoryAnalyzeResponse> getSpaceCategoryAnalyze(SpaceCategoryAnalyzeRequest spaceCategoryAnalyzeRequest, User loginUser);

    /**
    * 分析空间图片标签
    *
    * */
    List<SpaceTagAnalyzeResponse> getSpaceTagAnalyze(SpaceTagAnalyzeRequest spaceTagAnalyzeRequest, User loginUser);

    /**
    * 分析空间图片大小
    *
    * */
    List<SpaceSizeAnalyzeResponse> getSpaceSizeAnalyze(SpaceSizeAnalyzeRequest spaceSizeAnalyzeRequest, User loginUser);

    /**
     * 分析用户上传行为
     */
    List<SpaceUserAnalyzeResponse> getSpaceUserAnalyze(SpaceUserAnalyzeRequest spaceUserAnalyzeRequest, User loginUser);

    List<Space> getSpaceRankAnalyze(SpaceRankAnalyzeRequest spaceRankAnalyzeRequest, User loginUser);
}
