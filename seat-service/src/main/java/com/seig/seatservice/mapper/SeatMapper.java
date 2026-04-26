
package com.seig.seatservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.seig.common.domain.po.Seat; // 使用 common 模块的 PO
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SeatMapper extends BaseMapper<Seat> {
    // MyBatis-Plus 会自动生成基本的 CRUD 方法
    // 如果需要自定义 SQL，可以在这里添加方法
}