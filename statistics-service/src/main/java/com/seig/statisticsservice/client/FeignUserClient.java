package com.seig.statisticsservice.client;

import com.seig.common.domain.vo.Result;
import com.seig.common.domain.vo.UserStatisticsVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "user-service")
public interface FeignUserClient {
    
    @GetMapping("/user/statistics")
    Result<UserStatisticsVO> getUserStatistics();
}