package com.resumeai.server.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.resumeai.server.entity.User;
import org.apache.ibatis.annotations.Mapper;


@Mapper
public interface UserMapper
        extends BaseMapper<User> {

}