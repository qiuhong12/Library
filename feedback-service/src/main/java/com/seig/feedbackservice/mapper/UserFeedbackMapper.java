package com.seig.feedbackservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.seig.common.domain.po.UserFeedback;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserFeedbackMapper extends BaseMapper<UserFeedback> {

}
