package com.seig.statisticsservice.client;

import com.seig.common.domain.vo.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "feedback-service")
public interface FeignFeedbackClient {
    
    @GetMapping("/feedback/pending-count")
    Result<Long> getPendingFeedbackCount();
}
