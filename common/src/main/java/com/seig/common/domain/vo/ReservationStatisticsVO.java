package com.seig.common.domain.vo;

import lombok.Data;

import java.util.List;

@Data
public class ReservationStatisticsVO {
    private int totalReservations;
    private int completedReservations;
    private int cancelledReservations;
    private int violationReservations;
    private double completionRate;
    private List<DailyReservationVO> dailyReservations;
    
    @Data
    public static class DailyReservationVO {
        private String date;
        private int reservationCount;
    }
}