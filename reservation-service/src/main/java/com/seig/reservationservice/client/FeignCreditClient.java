package com.seig.reservationservice.client;

import com.seig.common.domain.vo.Result;
import com.seig.common.domain.vo.UserCreditVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "credit-service")
public interface FeignCreditClient {

    @PostMapping("/credit/process-event")
    Result<String> processReservationEvent(
            @RequestParam("userId") Long userId,
            @RequestParam("actionType") String actionType,
            @RequestParam("sourceId") String sourceId);
    
    @GetMapping("/credit/user")
    Result<UserCreditVO> getUserCredit(@RequestParam("userId") Long userId);
}
