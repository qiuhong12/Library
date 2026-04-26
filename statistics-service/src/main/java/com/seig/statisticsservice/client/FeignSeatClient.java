package com.seig.statisticsservice.client;

import com.seig.common.domain.vo.Result;
import com.seig.common.domain.vo.SeatStatisticsVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "seat-service")
public interface FeignSeatClient {

    @GetMapping("/seat/statistics")
    Result<SeatStatisticsVO> getSeatStatistics();
}