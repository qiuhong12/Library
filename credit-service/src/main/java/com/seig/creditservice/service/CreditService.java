package com.seig.creditservice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.domain.po.CreditRecord;
import com.seig.common.domain.po.CreditRule;
import com.seig.common.domain.po.UserCredit;
import com.seig.common.domain.vo.UserCreditVO;

import java.util.List;

public interface CreditService {

        UserCreditVO getUserCredit(Long userId);

        Page<CreditRecord> getCreditRecords(Long userId, Integer pageNum, Integer pageSize);

        List<CreditRule> getAllRules();

        CreditRule getRuleById(Long ruleId);

        CreditRule createRule(CreditRule rule);

        boolean updateRule(Long ruleId, CreditRule rule);

        boolean deleteRule(Long ruleId);

        boolean adjustCredit(Long userId, Integer changePoints, String sourceType, String sourceId, String remark,
                        Long ruleId);

        boolean processReservationEvent(Long userId, String actionType, String sourceId);

        UserCredit getOrCreateUserCredit(Long userId);

        Integer calculateLevel(Integer score);

        List<CreditRecord> getAllCreditRecords(Integer pageNum, Integer pageSize, String startDate, String endDate,
                        Long userId);

        List<CreditRecord> getViolationRecords(Integer pageNum, Integer pageSize, String startDate, String endDate,
                        Long userId);
}
