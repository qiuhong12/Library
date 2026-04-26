package com.seig.creditservice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.domain.po.CreditRecord;
import com.seig.common.domain.po.CreditRule;
import com.seig.common.domain.vo.UserCreditVO;
import com.seig.common.util.Result;
import com.seig.creditservice.service.CreditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

@RestController
@RequestMapping("/credit")
@Tag(name = "积分管理", description = "用户信用积分管理相关接口")
public class CreditController {

    @Autowired
    private CreditService creditService;

    @GetMapping("/score")
    @Operation(summary = "查询我的信用分")
    public Result<UserCreditVO> getMyCredit(@RequestHeader("X-User-Id") Long userId) {
        UserCreditVO creditVO = creditService.getUserCredit(userId);
        return Result.success(creditVO);
    }

    @GetMapping("/records")
    @Operation(summary = "查询积分变动记录")
    public Result<Page<CreditRecord>> getCreditRecords(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<CreditRecord> page = creditService.getCreditRecords(userId, pageNum, pageSize);
        return Result.success(page);
    }

    @GetMapping("/rules")
    @Operation(summary = "查询积分规则列表")
    public Result<List<CreditRule>> getAllRules() {
        List<CreditRule> rules = creditService.getAllRules();
        return Result.success(rules);
    }

    @GetMapping("/rules/{id}")
    @Operation(summary = "查询积分规则详情")
    public Result<CreditRule> getRuleById(@PathVariable Long id) {
        CreditRule rule = creditService.getRuleById(id);
        if (rule != null) {
            return Result.success(rule);
        } else {
            return Result.error("规则不存在");
        }
    }

    @PostMapping("/rules")
    @Operation(summary = "创建积分规则（管理员）")
    public Result<CreditRule> createRule(@RequestBody CreditRule rule) {
        CreditRule createdRule = creditService.createRule(rule);
        return Result.success("创建成功", createdRule);
    }

    @PutMapping("/rules/{id}")
    @Operation(summary = "更新积分规则（管理员）")
    public Result<String> updateRule(@PathVariable Long id, @RequestBody CreditRule rule) {
        boolean success = creditService.updateRule(id, rule);
        if (success) {
            return Result.success("更新成功");
        } else {
            return Result.error("更新失败");
        }
    }

    @DeleteMapping("/rules/{id}")
    @Operation(summary = "删除积分规则（管理员）")
    public Result<String> deleteRule(@PathVariable Long id) {
        boolean success = creditService.deleteRule(id);
        if (success) {
            return Result.success("删除成功");
        } else {
            return Result.error("删除失败");
        }
    }

    @PostMapping("/adjust")
    @Operation(summary = "手动调整积分（管理员）")
    public Result<String> adjustCredit(
            @RequestParam Long userId,
            @RequestParam Integer changePoints,
            @RequestParam(required = false, defaultValue = "手动调整") String sourceType,
            @RequestParam(required = false) String sourceId,
            @RequestParam(required = false) String remark,
            @RequestParam(required = false) Long ruleId) {
        boolean success = creditService.adjustCredit(userId, changePoints, sourceType, sourceId, remark, ruleId);
        if (success) {
            return Result.success("调整成功");
        } else {
            return Result.error("调整失败");
        }
    }

    @PostMapping("/process-event")
    @Operation(summary = "处理预约事件（内部调用）")
    public Result<String> processReservationEvent(
            @RequestParam Long userId,
            @RequestParam String actionType,
            @RequestParam String sourceId) {
        boolean success = creditService.processReservationEvent(userId, actionType, sourceId);
        if (success) {
            return Result.success("处理成功");
        } else {
            return Result.error("处理失败");
        }
    }

    @GetMapping("/user")
    @Operation(summary = "获取用户信用等级（内部调用）")
    public Result<UserCreditVO> getUserCredit(@RequestParam Long userId) {
        UserCreditVO creditVO = creditService.getUserCredit(userId);
        return Result.success(creditVO);
    }
    
    @GetMapping("/export/credit-records")
    @Operation(summary = "导出信用记录报表（管理员）")
    public void exportCreditRecords(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long userId,
            jakarta.servlet.http.HttpServletResponse response) throws Exception {
        List<CreditRecord> records = creditService.getAllCreditRecords(null, null, startDate, endDate, userId);
        
        // 设置响应头
        response.setContentType("application/vnd.ms-excel");
        response.setHeader("Content-Disposition", "attachment; filename=credit_records_" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xls");
        
        // 创建Excel工作簿
        Workbook workbook = new HSSFWorkbook();
        Sheet sheet = workbook.createSheet("信用记录");
        
        // 创建表头
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("用户ID");
        headerRow.createCell(1).setCellValue("变动分数");
        headerRow.createCell(2).setCellValue("变动后总分");
        headerRow.createCell(3).setCellValue("来源类型");
        headerRow.createCell(4).setCellValue("来源ID");
        headerRow.createCell(5).setCellValue("备注");
        headerRow.createCell(6).setCellValue("创建时间");
        
        // 填充数据
        int rowIndex = 1;
        for (CreditRecord record : records) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(record.getUserId());
            row.createCell(1).setCellValue(record.getChangePoints());
            row.createCell(2).setCellValue(record.getCurrentTotal());
            row.createCell(3).setCellValue(record.getSourceType());
            row.createCell(4).setCellValue(record.getSourceId());
            row.createCell(5).setCellValue(record.getRemark());
            row.createCell(6).setCellValue(record.getCreateTime().toString());
        }
        
        // 自适应列宽
        for (int i = 0; i < 7; i++) {
            sheet.autoSizeColumn(i);
        }
        
        // 写入响应
        workbook.write(response.getOutputStream());
        workbook.close();
    }
    
    @GetMapping("/export/violation-records")
    @Operation(summary = "导出违规记录报表（管理员）")
    public void exportViolationRecords(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long userId,
            jakarta.servlet.http.HttpServletResponse response) throws Exception {
        List<CreditRecord> records = creditService.getViolationRecords(null, null, startDate, endDate, userId);
        
        // 设置响应头
        response.setContentType("application/vnd.ms-excel");
        response.setHeader("Content-Disposition", "attachment; filename=violation_records_" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xls");
        
        // 创建Excel工作簿
        Workbook workbook = new HSSFWorkbook();
        Sheet sheet = workbook.createSheet("违规记录");
        
        // 创建表头
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("用户ID");
        headerRow.createCell(1).setCellValue("扣分数");
        headerRow.createCell(2).setCellValue("变动后总分");
        headerRow.createCell(3).setCellValue("来源类型");
        headerRow.createCell(4).setCellValue("来源ID");
        headerRow.createCell(5).setCellValue("备注");
        headerRow.createCell(6).setCellValue("创建时间");
        
        // 填充数据
        int rowIndex = 1;
        for (CreditRecord record : records) {
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(record.getUserId());
            row.createCell(1).setCellValue(Math.abs(record.getChangePoints())); // 显示绝对值
            row.createCell(2).setCellValue(record.getCurrentTotal());
            row.createCell(3).setCellValue(record.getSourceType());
            row.createCell(4).setCellValue(record.getSourceId());
            row.createCell(5).setCellValue(record.getRemark());
            row.createCell(6).setCellValue(record.getCreateTime().toString());
        }
        
        // 自适应列宽
        for (int i = 0; i < 7; i++) {
            sheet.autoSizeColumn(i);
        }
        
        // 写入响应
        workbook.write(response.getOutputStream());
        workbook.close();
    }
}
