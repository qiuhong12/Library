// seat-service/src/main/java/com/seig/seatservice/mapper/StudyAreaMapper.java
package com.seig.seatservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.seig.common.domain.po.StudyArea; // 使用 common 模块的 PO
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StudyAreaMapper extends BaseMapper<StudyArea> {
    // MyBatis-Plus 会自动生成基本的 CRUD 方法
}