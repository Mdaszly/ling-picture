package com.ling.lingpicturebackend.service;

import com.ling.lingpicturebackend.model.entits.SpaceUser;
import com.ling.lingpicturebackend.model.dto.spaceuser.SpaceUserAddRequest;
import com.ling.lingpicturebackend.model.dto.spaceuser.SpaceUserQueryRequest;
import com.ling.lingpicturebackend.model.vo.SpaceUserVO;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
* @author a1620
* @description 针对表【space_user(空间用户关联)】的数据库操作Service
* @createDate 2026-04-20 18:57:02
*/
public interface SpaceUserService extends IService<SpaceUser> {

    /**
     * 添加空间成员
     * @param spaceUserAddRequest 添加请求
     * @return id
     */
    long addSpaceUser(SpaceUserAddRequest spaceUserAddRequest);


    /**
     * 校验空间成员对象
     * @param spaceUser 空间用户
     * @param add 是否为添加
     */
    void validSpaceUser(SpaceUser spaceUser, boolean add);

    /**
     * 获取查询包装器
     * @param spaceUserQueryRequest 查询请求
     * @return 查询包装器
     */
    QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);

    /**
     * 获取空间用户VO
     * @param spaceUser 空间用户
     * @param request request
     * @return 空间用户VO
     */
    SpaceUserVO getSpaceUserVO(SpaceUser spaceUser, HttpServletRequest request);

    /**
     * 批量获取空间用户VO
     * @param spaceUserList 空间用户列表
     * @return 空间用户VO列表
     */
    List<SpaceUserVO> getSpaceUserVOList(List<SpaceUser> spaceUserList);


}

