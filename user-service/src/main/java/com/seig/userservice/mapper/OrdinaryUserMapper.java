package com.seig.userservice.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;


import com.seig.common.domain.po.OrdinaryUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrdinaryUserMapper extends BaseMapper<OrdinaryUser> {

}