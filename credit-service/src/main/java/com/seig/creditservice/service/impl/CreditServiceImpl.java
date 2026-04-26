package com.seig.creditservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.domain.po.CreditRecord;
import com.seig.common.domain.po.CreditRule;
import com.seig.common.domain.po.UserCredit;
import com.seig.common.domain.vo.UserCreditVO;
import com.seig.creditservice.mapper.CreditRecordMapper;
import com.seig.creditservice.mapper.CreditRuleMapper;
import com.seig.creditservice.mapper.UserCreditMapper;
import com.seig.creditservice.service.CreditService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class CreditServiceImpl implements CreditService {

    @Autowired
    private UserCreditMapper userCreditMapper;

    @Autowired
    private CreditRecordMapper creditRecordMapper;

    @Autowired
    private CreditRuleMapper creditRuleMapper;

    @Override
    public UserCreditVO getUserCredit(Long userId) {
        UserCredit userCredit = userCreditMapper.selectOne(
                new QueryWrapper<UserCredit>().eq("user_id", userId));

        if (userCredit == null) {
            userCredit = getOrCreateUserCredit(userId);
        }

        UserCreditVO vo = new UserCreditVO();
        BeanUtils.copyProperties(userCredit, vo);
        vo.setLevel(calculateLevel(userCredit.getCurrentScore()));
        return vo;
    }

    @Override
    public Page<CreditRecord> getCreditRecords(Long userId, Integer pageNum, Integer pageSize) {
        Page<CreditRecord> page = new Page<>(pageNum, pageSize);
        QueryWrapper<CreditRecord> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        return creditRecordMapper.selectPage(page, queryWrapper);
    }

    @Override
    public List<CreditRule> getAllRules() {
        QueryWrapper<CreditRule> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByAsc("id");
        return creditRuleMapper.selectList(queryWrapper);
    }

    @Override
    public CreditRule getRuleById(Long ruleId) {
        return creditRuleMapper.selectById(ruleId);
    }

    @Override
    @Transactional
    public CreditRule createRule(CreditRule rule) {
        rule.setUpdateTime(LocalDateTime.now());
        if (rule.getIsEnabled() == null) {
            rule.setIsEnabled(1);
        }
        creditRuleMapper.insert(rule);
        return rule;
    }

    @Override
    @Transactional
    public boolean updateRule(Long ruleId, CreditRule rule) {
        rule.setId(ruleId);
        rule.setUpdateTime(LocalDateTime.now());
        int rows = creditRuleMapper.updateById(rule);
        return rows > 0;
    }

    @Override
    @Transactional
    public boolean deleteRule(Long ruleId) {
        int rows = creditRuleMapper.deleteById(ruleId);
        return rows > 0;
    }

    @Override
    @Transactional
    public boolean adjustCredit(Long userId, Integer changePoints, String sourceType, String sourceId, String remark,
            Long ruleId) {
        // 只有积分有变化时才处理
        if (changePoints == 0) {
            return true;
        }

        UserCredit userCredit = getOrCreateUserCredit(userId);

        Integer oldScore = userCredit.getCurrentScore();
        Integer newScore = oldScore + changePoints;

        if (newScore < 0) {
            newScore = 0;
        } else if (newScore > 100) {
            newScore = 100;
        }

        userCredit.setCurrentScore(newScore);
        userCredit.setLevel(calculateLevel(newScore));
        userCredit.setUpdateTime(LocalDateTime.now());
        userCreditMapper.updateById(userCredit);

        CreditRecord record = new CreditRecord();
        record.setUserId(userId);
        record.setChangePoints(changePoints);
        record.setCurrentTotal(newScore);
        record.setSourceType(sourceType);
        record.setSourceId(sourceId);
        record.setRemark(remark);
        record.setRuleId(ruleId);
        creditRecordMapper.insert(record);

        return true;
    }

    @Override
    @Transactional
    public boolean processReservationEvent(Long userId, String actionType, String sourceId) {
        CreditRule rule = null;
        Long ruleId = null;

        // 检查是否为规则ID格式：rule_{ruleId}
        if (actionType.startsWith("rule_")) {
            try {
                ruleId = Long.parseLong(actionType.substring(5));
                rule = creditRuleMapper.selectById(ruleId);
            } catch (NumberFormatException e) {
                return false;
            }
        } else {
            // 传统的actionType匹配
            QueryWrapper<CreditRule> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("action_type", actionType)
                    .eq("is_enabled", 1);
            rule = creditRuleMapper.selectOne(queryWrapper);
            if (rule != null) {
                ruleId = rule.getId();
            }
        }

        if (rule == null || rule.getIsEnabled() != 1) {
            return false;
        }

        return adjustCredit(userId, rule.getPoints(), "预约", sourceId, rule.getDescription(), ruleId);
    }

    @Override
    public UserCredit getOrCreateUserCredit(Long userId) {
        QueryWrapper<UserCredit> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        UserCredit userCredit = userCreditMapper.selectOne(queryWrapper);

        if (userCredit == null) {
            userCredit = new UserCredit();
            userCredit.setUserId(userId);
            userCredit.setCurrentScore(100);
            userCredit.setLevel(calculateLevel(100));
            userCredit.setUpdateTime(LocalDateTime.now());
            userCreditMapper.insert(userCredit);
        }

        return userCredit;
    }

    @Override
    public Integer calculateLevel(Integer score) {
        if (score >= 90) {
            return 1;
        } else if (score >= 80) {
            return 2;
        } else if (score >= 60) {
            return 3;
        } else {
            return 4;
        }
    }

    @Override
    public List<CreditRecord> getAllCreditRecords(Integer pageNum, Integer pageSize, String startDate, String endDate,
            Long userId) {
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<CreditRecord> queryWrapper = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();

        if (userId != null) {
            queryWrapper.eq("user_id", userId);
        }

        if (startDate != null && !startDate.isEmpty()) {
            try {
                java.time.LocalDate start = java.time.LocalDate.parse(startDate);
                queryWrapper.ge("create_time", start.atStartOfDay());
            } catch (Exception e) {
                log.warn("开始日期格式错误: {}", startDate, e);
            }
        }

        if (endDate != null && !endDate.isEmpty()) {
            try {
                java.time.LocalDate end = java.time.LocalDate.parse(endDate);
                queryWrapper.le("create_time", end.plusDays(1).atStartOfDay().minusSeconds(1));
            } catch (Exception e) {
                log.warn("结束日期格式错误: {}", endDate, e);
            }
        }

        queryWrapper.orderByDesc("create_time");

        if (pageNum != null && pageSize != null) {
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<CreditRecord> page = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                    pageNum, pageSize);
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<CreditRecord> result = creditRecordMapper
                    .selectPage(page, queryWrapper);
            return result.getRecords();
        } else {
            return creditRecordMapper.selectList(queryWrapper);
        }
    }

    @Override
    public List<CreditRecord> getViolationRecords(Integer pageNum, Integer pageSize, String startDate, String endDate,
            Long userId) {
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<CreditRecord> queryWrapper = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();

        // 违规记录通常是扣分记录，changePoints为负数
        queryWrapper.lt("change_points", 0);

        if (userId != null) {
            queryWrapper.eq("user_id", userId);
        }

        if (startDate != null && !startDate.isEmpty()) {
            try {
                java.time.LocalDate start = java.time.LocalDate.parse(startDate);
                queryWrapper.ge("create_time", start.atStartOfDay());
            } catch (Exception e) {
                log.warn("开始日期格式错误: {}", startDate, e);
            }
        }

        if (endDate != null && !endDate.isEmpty()) {
            try {
                java.time.LocalDate end = java.time.LocalDate.parse(endDate);
                queryWrapper.le("create_time", end.plusDays(1).atStartOfDay().minusSeconds(1));
            } catch (Exception e) {
                log.warn("结束日期格式错误: {}", endDate, e);
            }
        }

        queryWrapper.orderByDesc("create_time");

        if (pageNum != null && pageSize != null) {
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<CreditRecord> page = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                    pageNum, pageSize);
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<CreditRecord> result = creditRecordMapper
                    .selectPage(page, queryWrapper);
            return result.getRecords();
        } else {
            return creditRecordMapper.selectList(queryWrapper);
        }
    }
}
