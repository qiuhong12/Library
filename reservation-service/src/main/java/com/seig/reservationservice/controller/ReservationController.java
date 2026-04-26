
package com.seig.reservationservice.controller;

import com.seig.common.domain.dto.CreateReservationRequest;
import com.seig.common.domain.vo.ReservationListVO;
import com.seig.common.domain.vo.ReservationVO;
import com.seig.common.exception.BusinessException;
import com.seig.common.util.Result;
import com.seig.reservationservice.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "预约管理")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    @Operation(summary = "创建预约")
    @PostMapping
    public Result<Long> createReservation(
            @RequestBody CreateReservationRequest request,
            @RequestHeader("X-User-Id") Long userId) {
        try {
            Long id = reservationService.createReservation(request, userId);
            return Result.success(id);
        } catch (BusinessException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("预约失败，请稍后重试");
        }
    }

    @Operation(summary = "查询我的预约")
    @GetMapping("/me")
    public Result<com.baomidou.mybatisplus.core.metadata.IPage<ReservationListVO>> getMyReservations(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        try {
            com.baomidou.mybatisplus.core.metadata.IPage<ReservationListVO> page = reservationService
                    .getMyReservations(userId, pageNum, pageSize);
            return Result.success(page);
        } catch (Exception e) {
            return Result.error("查询预约失败");
        }
    }

    @Operation(summary = "查询预约详情")
    @GetMapping("/detail/{id}")
    public Result<ReservationVO> getReservationById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-Admin-Id", required = false) Long adminId) {
        try {
            ReservationVO vo = null;
            if (adminId != null) {
                // 管理员查询，不需要检查userId匹配
                vo = reservationService.getReservationByIdForAdmin(id, adminId);
            } else if (userId != null) {
                // 普通用户查询，需要检查userId匹配
                vo = reservationService.getReservationById(id, userId);
            } else {
                return Result.error("缺少用户标识");
            }
            return Result.success(vo);
        } catch (BusinessException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("查询预约详情失败");
        }
    }

    @Operation(summary = "签到")
    @PutMapping("/{id}/check-in")
    public Result<Void> checkIn(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        try {
            reservationService.checkIn(id, userId);
            return Result.success(null);
        } catch (BusinessException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("签到失败");
        }
    }

    @Operation(summary = "离座")
    @PutMapping("/{id}/leave")
    public Result<Void> leave(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        try {
            reservationService.leave(id, userId);
            return Result.success(null);
        } catch (BusinessException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("离座失败");
        }
    }

    @Operation(summary = "暂离")
    @PutMapping("/{id}/temporarily-leave")
    public Result<Void> temporarilyLeave(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        try {
            reservationService.temporarilyLeave(id, userId);
            return Result.success(null);
        } catch (BusinessException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("暂离失败");
        }
    }

    @Operation(summary = "返回续用")
    @PutMapping("/{id}/return-to-use")
    public Result<Void> returnToUse(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        try {
            reservationService.returnToUse(id, userId);
            return Result.success(null);
        } catch (BusinessException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("返回续用失败");
        }
    }

    @Operation(summary = "取消预约")
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        try {
            reservationService.cancel(id, userId);
            return Result.success(null);
        } catch (BusinessException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("取消预约失败");
        }
    }

    // ========== 管理员接口 ==========
    @Operation(summary = "标记违规（管理员）")
    @PutMapping("/{id}/violation")
    public Result<Void> markViolation(
            @PathVariable Long id,
            @RequestParam Long ruleId) {
        try {
            reservationService.markViolation(id, ruleId);
            return Result.success(null);
        } catch (Exception e) {
            return Result.error("标记违规失败");
        }
    }

    @Operation(summary = "释放违规座位（管理员）")
    @PutMapping("/{id}/release-violation")
    public Result<Void> releaseViolationSeat(
            @PathVariable Long id) {
        try {
            reservationService.releaseViolationSeat(id);
            return Result.success(null);
        } catch (Exception e) {
            return Result.error("释放违规座位失败");
        }
    }

    @Operation(summary = "查询所有预约记录（管理员）")
    @GetMapping
    public Result<List<ReservationListVO>> getAllReservations(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String date) {
        try {
            List<ReservationListVO> list = reservationService.getAllReservations(pageNum, pageSize, status, date);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error("查询预约记录失败");
        }
    }

    @Operation(summary = "获取指定区域内有有效预约的用户ID列表")
    @GetMapping("/area/{areaId}/users")
    public Result<List<Long>> getUsersWithValidReservationsInArea(
            @PathVariable Long areaId) {
        try {
            List<Long> userIds = reservationService.getUsersWithValidReservationsInArea(areaId);
            return Result.success(userIds);
        } catch (Exception e) {
            return Result.error("查询区域用户失败");
        }
    }

    @GetMapping("/statistics")
    @Operation(summary = "获取预约统计数据")
    public Result<com.seig.common.domain.vo.ReservationStatisticsVO> getReservationStatistics() {
        try {
            com.seig.common.domain.vo.ReservationStatisticsVO statistics = reservationService
                    .getReservationStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            return Result.error("查询预约统计数据失败");
        }
    }

    @GetMapping("/statistics/date-range")
    @Operation(summary = "根据日期范围获取预约统计数据")
    public Result<com.seig.common.domain.vo.ReservationStatisticsVO> getReservationStatisticsByDateRange(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            com.seig.common.domain.vo.ReservationStatisticsVO statistics = reservationService
                    .getReservationStatisticsByDateRange(startDate, endDate);
            return Result.success(statistics);
        } catch (Exception e) {
            return Result.error("查询预约统计数据失败");
        }
    }

    @GetMapping("/current-occupancy")
    @Operation(summary = "获取当前在座人数")
    public Result<Integer> getCurrentOccupancy() {
        try {
            int count = reservationService.getCurrentOccupancy();
            return Result.success(count);
        } catch (Exception e) {
            return Result.error("查询当前在座人数失败");
        }
    }
}