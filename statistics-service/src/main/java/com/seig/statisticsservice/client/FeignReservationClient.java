package com.seig.statisticsservice.client;

import com.seig.common.domain.vo.Result;
import com.seig.common.domain.vo.ReservationStatisticsVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "reservation-service")
public interface FeignReservationClient {
    
    @GetMapping("/api/reservations/statistics")
    Result<ReservationStatisticsVO> getReservationStatistics();
    
    @GetMapping("/api/reservations/statistics/date-range")
    Result<ReservationStatisticsVO> getReservationStatisticsByDateRange(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate);
    
    @GetMapping("/api/reservations/current-occupancy")
    Result<Integer> getCurrentOccupancy();
}