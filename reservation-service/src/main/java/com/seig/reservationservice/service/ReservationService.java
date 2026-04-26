// reservation-service/src/main/java/com/seig/reservation/service/ReservationService.java
package com.seig.reservationservice.service;

import com.seig.common.domain.dto.CreateReservationRequest;
import com.seig.common.domain.vo.ReservationListVO;
import com.seig.common.domain.vo.ReservationVO;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface ReservationService {

    /**
     * 创建预约
     * 
     * @param request 创建请求
     * @param userId  当前用户ID（从网关 header 获取）
     * @return 订单ID
     */
    Long createReservation(CreateReservationRequest request, Long userId);

    /**
     * 查询我的预约（分页）
     */
    com.baomidou.mybatisplus.core.metadata.IPage<ReservationListVO> getMyReservations(Long userId, Integer pageNum,
            Integer pageSize);

    /**
     * 查询预约详情
     */
    ReservationVO getReservationById(Long id, Long userId);

    /**
     * 管理员查询预约详情
     */
    ReservationVO getReservationByIdForAdmin(Long id, Long adminId);

    /**
     * 签到
     */
    void checkIn(Long reservationId, Long userId);

    /**
     * 离座
     */
    void leave(Long reservationId, Long userId);

    /**
     * 暂离
     */
    void temporarilyLeave(Long reservationId, Long userId);

    /**
     * 返回续用
     */
    void returnToUse(Long reservationId, Long userId);

    /**
     * 取消预约
     */
    void cancel(Long reservationId, Long userId);

    void markViolation(Long reservationId, Long ruleId);

    @Transactional
    void releaseViolationSeat(Long reservationId);

    /**
     * 查询所有预约记录（管理员）
     */
    List<ReservationListVO> getAllReservations(Integer pageNum, Integer pageSize, Integer status, String date);

    /**
     * 获取指定区域内有有效预约的用户ID列表
     * 有效预约状态包括：待签到、使用中、暂离
     */
    List<Long> getUsersWithValidReservationsInArea(Long areaId);

    /**
     * 获取预约统计数据
     * 
     * @return 预约统计数据
     */
    com.seig.common.domain.vo.ReservationStatisticsVO getReservationStatistics();

    /**
     * 根据日期范围获取预约统计数据
     * 
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 预约统计数据
     */
    com.seig.common.domain.vo.ReservationStatisticsVO getReservationStatisticsByDateRange(String startDate,
            String endDate);

    /**
     * 获取当前在座人数
     * 
     * @return 当前在座人数
     */
    int getCurrentOccupancy();
}