package com.seig.statisticsservice.service;

import com.seig.common.domain.vo.StatisticsVO;
import com.seig.common.domain.vo.SeatStatisticsVO;
import com.seig.common.domain.vo.ReservationStatisticsVO;
import com.seig.common.domain.vo.UserStatisticsVO;

public interface StatisticsService {

    StatisticsVO getSystemStatistics();

    SeatStatisticsVO getSeatStatistics();

    ReservationStatisticsVO getReservationStatistics();

    UserStatisticsVO getUserStatistics();

    ReservationStatisticsVO getReservationStatisticsByDateRange(String startDate, String endDate);
}