// reservation-service/src/main/java/com/seig/reservation/mapper/ReservationMapper.java
package com.seig.reservationservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.seig.common.domain.po.ReservationOrder;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;


public interface ReservationMapper extends BaseMapper<ReservationOrder> {

    /**
     * 检查座位时段冲突
     * 存在重叠：(startTime < 传入.endTime) AND (endTime > 传入.startTime)
     */
    boolean existsConflict(
            @Param("seatId") Long seatId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}