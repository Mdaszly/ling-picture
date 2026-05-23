package com.ling.lingpicturebackend.mapper;

import com.ling.lingpicturebackend.model.entits.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author a1620
 * @description 针对表【user(用户)】的数据库操作Mapper
 * @createDate 2026-04-01 18:07:33
 * @Entity com.ling.lingpicturebackend.model.entits.User
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
    /**
     * 判断是否为管理员
     *
     * @param user
     * @return
     */
    boolean isAdmin(User user);

}




