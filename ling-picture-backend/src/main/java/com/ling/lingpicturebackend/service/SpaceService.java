package com.ling.lingpicturebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ling.lingpicturebackend.model.dto.space.SpaceAddRequest;
import com.ling.lingpicturebackend.model.dto.space.SpaceQueryRequest;
import com.ling.lingpicturebackend.model.entits.Space;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.vo.SpaceVO;
import jakarta.servlet.http.HttpServletRequest;

/**
 * @author a1620
 * @description 针对表【space(空间)】的数据库操作Service
 * @createDate 2026-04-13 13:16:04
 */
public interface SpaceService extends IService<Space> {

    void validSpace(Space space, boolean add);

    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);

    SpaceVO getSpaceVO(Space space, HttpServletRequest request);

    Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request);

    long addSpace(SpaceAddRequest spaceAddRequest, User loginUser);


    /**
     * 根据空间级别，自动填充限额
     *
     * @param space 空间对象
     */
    void fillSpaceBySpaceLevel(Space space);

    /**
     * 校验空间权限
     *
     * @param space     空间对象
     * @param loginUser 当前登录用户
     */
    void checkSpaceAuth(Space space, User loginUser);

}
