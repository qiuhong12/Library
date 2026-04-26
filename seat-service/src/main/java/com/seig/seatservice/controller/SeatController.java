// seat-service/src/main/java/com/seig/seatservice/controller/SeatController.java
package com.seig.seatservice.controller;

import com.seig.common.domain.dto.CreateSeatRequest;
import com.seig.common.domain.dto.CreateStudyAreaRequest; // 引入公共 DTO
import com.seig.common.domain.dto.UpdateSeatRequest;
import com.seig.common.domain.dto.UpdateStudyAreaRequest; // 引入公共 DTO
import com.seig.common.domain.po.Seat; // 引入公共 PO
import com.seig.common.domain.po.StudyArea; // 引入公共 PO
import com.seig.common.domain.vo.SeatStatusVO; // 引入公共 VO
import com.seig.common.util.Result;
import com.seig.seatservice.service.SeatService;
import com.seig.seatservice.util.UserContext; // 引入服务特定工具类
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/seat")
@Tag(name = "座位管理", description = "座位状态、区域信息、座位增删改查等接口")
public class SeatController {

    @Autowired
    private SeatService seatService;

    // --- 公共接口 (普通用户和管理员都可以访问) ---

    @GetMapping("/areas")
    @Operation(summary = "查询区域列表")
    public Result<List<StudyArea>> getStudyAreas(@RequestParam(required = false) Integer status) {
        // 普通用户也可以查询区域，无需特殊权限
        List<StudyArea> areas = seatService.getStudyAreas(status);
        return Result.success(areas);
    }

    @GetMapping("/areas/{id}")
    @Operation(summary = "查询单个区域详情")
    public Result<StudyArea> getStudyAreaById(@PathVariable Long id) {
        // 普通用户也可以查询区域详情，无需特殊权限
        StudyArea area = seatService.getStudyAreaById(id);
        if (area != null) {
            return Result.success(area);
        } else {
            return Result.error("区域不存在");
        }
    }

    @GetMapping("/areas/{areaId}/seats")
    @Operation(summary = "查询指定区域座位状态")
    public Result<List<SeatStatusVO>> getSeatStatusListByArea(
            @PathVariable Long areaId,
            @RequestParam(required = false) String dateStr) {

        // 普通用户也可以查询座位状态，无需特殊权限
        LocalDate date = null;
        if (dateStr != null && !dateStr.isEmpty()) {
            try {
                date = LocalDate.parse(dateStr);
            } catch (Exception e) {
                return Result.error("日期格式不正确，应为 YYYY-MM-DD");
            }
        }

        List<SeatStatusVO> seatStatusList = seatService.getSeatStatusListByArea(areaId, date);
        return Result.success(seatStatusList);
    }

    @GetMapping("/seats/{seatId}")
    @Operation(summary = "获取座位详情")
    public Result<Seat> getSeatById(@PathVariable Long seatId) {
        // 普通用户也可以查询座位详情，无需特殊权限
        Seat seat = seatService.getSeatById(seatId);
        if (seat != null) {
            return Result.success(seat);
        } else {
            return Result.error("座位不存在");
        }
    }

    // --- 管理员相关接口 (需要权限控制) ---

    // --- 座位管理 ---
    @PostMapping("/seats")
    @Operation(summary = "创建座位 (管理员)")
    public Result<Long> createSeat(@RequestBody @Valid CreateSeatRequest request) {
        String userRole = UserContext.getUserRole();
        // if (!"ADMIN".equals(userRole)) {
        // return Result.error(403, "权限不足，仅管理员可执行此操作");
        // }

        Long newId = seatService.createSeat(request);
        if (newId != null) {
            // 事务提交后同步到ES
            seatService.syncSeatToES(newId);
            return Result.success("创建成功", newId);
        } else {
            return Result.error("创建失败");
        }
    }

    @DeleteMapping("/seats/{id}")
    @Operation(summary = "删除座位 (管理员)")
    public Result<String> deleteSeat(@PathVariable Long id) {
        String userRole = UserContext.getUserRole();
        // if (!"ADMIN".equals(userRole)) {
        // return Result.error(403, "权限不足，仅管理员可执行此操作");
        // }

        boolean success = seatService.deleteSeat(id);
        if (success) {
            return Result.success("删除成功");
        } else {
            return Result.error("删除失败");
        }
    }

    @PutMapping("/seats/{id}")
    @Operation(summary = "更新座位信息 (管理员)")
    public Result<String> updateSeat(
            @PathVariable Long id,
            @RequestBody @Valid UpdateSeatRequest request) {

        // String userRole = UserContext.getUserRole();
        // if (!"ADMIN".equals(userRole)) {
        // return Result.error(403, "权限不足，仅管理员可执行此操作");
        // }

        boolean success = seatService.updateSeat(id, request);
        if (success) {
            return Result.success("更新成功");
        } else {
            return Result.error("更新失败");
        }
    }

    @GetMapping("/seats") // 注意：这个路径与 /seats/{id} 不冲突，因为 /{id} 是精确匹配
    @Operation(summary = "查询座位列表 (管理员)")
    public Result<List<Seat>> getSeatList(
            @RequestParam(required = false) Long areaId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {

        // String userRole = UserContext.getUserRole();
        // if (!"ADMIN".equals(userRole)) {
        // return Result.error(403, "权限不足，仅管理员可执行此操作");
        // }

        List<Seat> seats = seatService.getSeatList(areaId, status, page, size);
        return Result.success(seats);
    }

    // --- 区域管理 ---
    @PutMapping("/seats/{seatId}/status")
    @Operation(summary = "更新座位状态 (管理员)")
    public Result<String> updateSeatStatus(
            @PathVariable Long seatId,
            @RequestParam Integer status) {

        // String userRole = UserContext.getUserRole();
        // if (!"ADMIN".equals(userRole)) {
        // return Result.error(403, "权限不足，仅管理员可执行此操作");
        // }

        // 查询座位信息，获取区域ID
        Seat seat = seatService.getSeatById(seatId);
        Long areaId = seat != null ? seat.getAreaId() : null;

        boolean success = seatService.updateSeatStatus(seatId, status);
        if (success) {
            // 事务提交后同步到ES
            seatService.syncSeatStatusToES(seatId, areaId);
            return Result.success("更新成功");
        } else {
            return Result.error("更新失败");
        }
    }

    @PutMapping("/areas/{id}")
    @Operation(summary = "更新区域信息 (管理员)")
    public Result<String> updateStudyArea(
            @PathVariable Long id,
            @RequestBody @Valid UpdateStudyAreaRequest request) {

        // String userRole = UserContext.getUserRole();
        // if (!"ADMIN".equals(userRole)) {
        // return Result.error(403, "权限不足，仅管理员可执行此操作");
        // }

        boolean success = seatService.updateStudyArea(id, request);
        if (success) {
            // 事务提交后同步到ES
            seatService.syncAreaToES(id);
            return Result.success("更新成功");
        } else {
            return Result.error("更新失败");
        }
    }

    @PostMapping("/areas")
    @Operation(summary = "创建区域 (管理员)")
    public Result<Long> createStudyArea(@RequestBody @Valid CreateStudyAreaRequest request) {
        String userRole = UserContext.getUserRole();
        // if (!"ADMIN".equals(userRole)) {
        // return Result.error(403, "权限不足，仅管理员可执行此操作");
        // }

        Long newId = seatService.createStudyArea(request);
        if (newId != null) {
            // 事务提交后同步到ES
            seatService.syncAreaToES(newId);
            return Result.success("创建成功", newId);
        } else {
            return Result.error("创建失败");
        }
    }

    @DeleteMapping("/areas/{id}")
    @Operation(summary = "删除区域 (管理员)")
    public Result<String> deleteStudyArea(@PathVariable Long id) {
        String userRole = UserContext.getUserRole();
        // if (!"ADMIN".equals(userRole)) {
        // return Result.error(403, "权限不足，仅管理员可执行此操作");
        // }

        boolean success = seatService.deleteStudyArea(id);
        if (success) {
            return Result.success("删除成功");
        } else {
            return Result.error("删除失败");
        }
    }

    @PutMapping("/areas/{areaId}/available-seats")
    @Operation(summary = "更新区域可用座位数")
    public Result<String> updateAreaAvailableSeats(
            @PathVariable Long areaId,
            @RequestParam Integer change) {
        boolean success = seatService.updateAreaAvailableSeats(areaId, change);
        if (success) {
            return Result.success("更新成功");
        } else {
            return Result.error("更新失败");
        }
    }

    @GetMapping("/statistics")
    @Operation(summary = "获取座位统计数据")
    public Result<com.seig.common.domain.vo.SeatStatisticsVO> getSeatStatistics() {
        com.seig.common.domain.vo.SeatStatisticsVO statistics = seatService.getSeatStatistics();
        return Result.success(statistics);
    }
}