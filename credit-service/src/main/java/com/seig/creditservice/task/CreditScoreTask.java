package com.seig.creditservice.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.seig.common.domain.po.CreditRecord;
import com.seig.common.domain.po.UserCredit;
import com.seig.creditservice.mapper.CreditRecordMapper;
import com.seig.creditservice.mapper.UserCreditMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 信用分定时任务
 * 每天凌晨4点为信用分低于100的用户增加5分
 */
@Component
public class CreditScoreTask {

    private static final Logger log = LoggerFactory.getLogger(CreditScoreTask.class);

    @Autowired
    private UserCreditMapper userCreditMapper;

    @Autowired
    private CreditRecordMapper creditRecordMapper;

    /**
     * 每天凌晨4点执行
     * 为信用分低于100的用户增加5分
     */
    @Scheduled(cron = "0 0 4 * * ?")
    @Transactional
    public void increaseCreditScoreDaily() {
        log.info("开始执行每日信用分增加任务");
        
        // 查询所有信用分低于100的用户
        QueryWrapper<UserCredit> queryWrapper = new QueryWrapper<>();
        queryWrapper.lt("current_score", 100);
        List<UserCredit> userCredits = userCreditMapper.selectList(queryWrapper);
        
        log.info("找到 {} 个信用分低于100的用户", userCredits.size());
        
        // 为每个用户增加5分信用分，最多不超过100分
        for (UserCredit userCredit : userCredits) {
            try {
                int currentScore = userCredit.getCurrentScore();
                int newScore = currentScore + 5;
                if (newScore > 100) {
                    newScore = 100;
                }
                
                // 更新用户信用分
                userCredit.setCurrentScore(newScore);
                userCredit.setUpdateTime(LocalDateTime.now());
                userCreditMapper.updateById(userCredit);
                
                // 记录信用分变化
                CreditRecord record = new CreditRecord();
                record.setUserId(userCredit.getUserId());
                record.setChangePoints(5);
                record.setCurrentTotal(newScore);
                record.setSourceType("DAILY_INCREASE");
                record.setSourceId("0"); // sourceId是String类型，设置为"0"
                record.setRemark("每日信用分增加");
                creditRecordMapper.insert(record);
                
                log.info("用户 {} 信用分从 {} 增加到 {}", 
                        userCredit.getUserId(), currentScore, newScore);
            } catch (Exception e) {
                log.error("处理用户 {} 信用分增加失败", userCredit.getUserId(), e);
                // 单个用户处理失败不影响其他用户
            }
        }
        
        log.info("每日信用分增加任务执行完成");
    }
}
