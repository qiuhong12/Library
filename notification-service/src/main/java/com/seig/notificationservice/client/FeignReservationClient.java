package com.seig.notificationservice.client;

import com.seig.common.domain.vo.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "reservation-service")
public interface FeignReservationClient {

    /**
     * 获取指定区域内有有效预约的用户ID列表
     * 有效预约状态包括：待签到、使用中、暂离
     */
    @GetMapping("/api/reservations/area/{areaId}/users")
    Result<List<Long>> getUsersWithValidReservationsInArea(@PathVariable("areaId") Long areaId);
}
