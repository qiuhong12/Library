package com.seig.common.domain.vo;

import lombok.Data;

@Data
public class StatisticsVO {
    private SeatStatisticsVO seatStatistics;
    private ReservationStatisticsVO reservationStatistics;
    private UserStatisticsVO userStatistics;
    private Integer currentOccupancy; // 当前在座人数
    private Integer pendingFeedbackCount; // 待处理咨询投诉数量
}