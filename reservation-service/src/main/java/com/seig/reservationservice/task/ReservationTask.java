package com.seig.reservationservice.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.seig.common.domain.po.ReservationOrder;
import com.seig.common.enums.ReservationStatus;
import com.seig.reservationservice.client.FeignCreditClient;
import com.seig.reservationservice.mapper.ReservationMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
public class ReservationTask {

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private FeignCreditClient creditClient;

    // 定时任务：检查过期订单和暂离超时订单
    @Scheduled(cron = "0 */1 * * * ?") // 每分钟执行一次
    @Transactional
    public void checkExpiredReservations() {
        log.info("开始检查过期订单和暂离超时订单");

        try {
            // 1. 检查过期订单：开始时间超过30分钟的待签到订单
            checkExpiredOrders();

            // 2. 检查暂离超时订单：暂离时间超过30分钟的订单
            checkTemporarilyLeftOrders();

            // 3. 检查订单结束后10分钟未离座的订单
            checkOrderEndTimeExpired();
        } catch (Exception e) {
            log.error("检查过期订单和暂离超时订单失败", e);
        }
    }

    // 检查过期订单：开始时间已经过去且超过30分钟的待签到订单
    private void checkExpiredOrders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime thirtyMinutesAgo = now.minusMinutes(30);
        LocalDate today = now.toLocalDate();

        // 查询今天的、开始时间在30分钟前且状态为待签到的订单
        List<ReservationOrder> expiredOrders = reservationMapper.selectList(
                new LambdaQueryWrapper<ReservationOrder>()
                        .eq(ReservationOrder::getStatus, ReservationStatus.PENDING.getCode())
                        .eq(ReservationOrder::getReserveDate, today)
                        .lt(ReservationOrder::getStartTime, thirtyMinutesAgo));

        for (ReservationOrder order : expiredOrders) {
            try {
                // 标记为违规
                order.setStatus(ReservationStatus.VIOLATION.getCode());
                order.setUpdateTime(now);
                reservationMapper.updateById(order);

                // 调用积分服务：占座不用扣分
                creditClient.processReservationEvent(order.getUserId(), "占座不用", order.getOrderNo());
                log.info("过期订单已标记为违规，orderId: {}, userId: {}, startTime: {}", order.getId(), order.getUserId(),
                        order.getStartTime());
            } catch (Exception e) {
                log.error("处理过期订单失败，orderId: {}", order.getId(), e);
            }
        }
    }

    // 检查暂离超时订单：暂离时间超过30分钟的订单
    private void checkTemporarilyLeftOrders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime thirtyMinutesAgo = now.minusMinutes(30);

        // 查询暂离时间超过30分钟的订单
        List<ReservationOrder> temporarilyLeftOrders = reservationMapper.selectList(
                new LambdaQueryWrapper<ReservationOrder>()
                        .eq(ReservationOrder::getStatus, ReservationStatus.TEMPORARILY_LEFT.getCode())
                        .lt(ReservationOrder::getUpdateTime, thirtyMinutesAgo));



        for (ReservationOrder order : temporarilyLeftOrders) {
            try {
                // 标记为违规
                order.setStatus(ReservationStatus.VIOLATION.getCode());
                order.setUpdateTime(now);
                reservationMapper.updateById(order);

                // 调用积分服务：占座不用扣分
                creditClient.processReservationEvent(order.getUserId(), "占座不用", order.getOrderNo());
                log.info("暂离超时订单已标记为违规，orderId: {}, userId: {}", order.getId(), order.getUserId());
            } catch (Exception e) {
                log.error("处理暂离超时订单失败，orderId: {}", order.getId(), e);
            }
        }
    }

    // 检查订单结束后10分钟未离座的订单
    private void checkOrderEndTimeExpired() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tenMinutesAgo = now.minusMinutes(10);

        // 查询订单结束时间在10分钟前且状态为使用中的订单
        List<ReservationOrder> endTimeExpiredOrders = reservationMapper.selectList(
                new LambdaQueryWrapper<ReservationOrder>()
                        .eq(ReservationOrder::getStatus, ReservationStatus.CHECKED_IN.getCode())
                        .lt(ReservationOrder::getEndTime, tenMinutesAgo));



        for (ReservationOrder order : endTimeExpiredOrders) {
            try {
                // 标记为违规
                order.setStatus(ReservationStatus.VIOLATION.getCode());
                order.setUpdateTime(now);
                reservationMapper.updateById(order);

                // 调用积分服务：未离座扣分
                creditClient.processReservationEvent(order.getUserId(), "未离座", order.getOrderNo());
                log.info("订单结束后10分钟未离座已标记为违规，orderId: {}, userId: {}, endTime: {}",
                        order.getId(), order.getUserId(), order.getEndTime());
            } catch (Exception e) {
                log.error("处理订单结束后未离座失败，orderId: {}", order.getId(), e);
            }
        }
    }
}
