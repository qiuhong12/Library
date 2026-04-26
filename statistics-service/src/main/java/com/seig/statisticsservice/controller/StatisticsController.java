package com.seig.statisticsservice.controller;

import com.seig.common.domain.vo.StatisticsVO;
import com.seig.common.domain.vo.SeatStatisticsVO;
import com.seig.common.domain.vo.ReservationStatisticsVO;
import com.seig.common.domain.vo.UserStatisticsVO;
import com.seig.common.util.Result;
import com.seig.statisticsservice.service.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/statistics")
@Tag(name = "统计管理", description = "系统统计数据相关接口")
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    @GetMapping("/system")
    @Operation(summary = "获取系统统计数据")
    public Result<StatisticsVO> getSystemStatistics() {
        StatisticsVO statistics = statisticsService.getSystemStatistics();
        return Result.success(statistics);
    }

    @GetMapping("/seat")
    @Operation(summary = "获取座位统计数据")
    public Result<SeatStatisticsVO> getSeatStatistics() {
        SeatStatisticsVO statistics = statisticsService.getSeatStatistics();
        return Result.success(statistics);
    }

    @GetMapping("/reservation")
    @Operation(summary = "获取预约统计数据")
    public Result<ReservationStatisticsVO> getReservationStatistics() {
        ReservationStatisticsVO statistics = statisticsService.getReservationStatistics();
        return Result.success(statistics);
    }

    @GetMapping("/reservation/date-range")
    @Operation(summary = "根据日期范围获取预约统计数据")
    public Result<ReservationStatisticsVO> getReservationStatisticsByDateRange(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        ReservationStatisticsVO statistics = statisticsService.getReservationStatisticsByDateRange(startDate, endDate);
        return Result.success(statistics);
    }

    @GetMapping("/user")
    @Operation(summary = "获取用户统计数据")
    public Result<UserStatisticsVO> getUserStatistics() {
        UserStatisticsVO statistics = statisticsService.getUserStatistics();
        return Result.success(statistics);
    }
}