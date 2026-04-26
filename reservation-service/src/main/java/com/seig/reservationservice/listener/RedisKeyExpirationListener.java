package com.seig.reservationservice.listener;

import com.seig.common.domain.po.ReservationOrder;
import com.seig.common.enums.ReservationStatus;
import com.seig.reservationservice.client.FeignCreditClient;
import com.seig.reservationservice.mapper.ReservationMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.listener.KeyExpirationEventMessageListener;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
public class RedisKeyExpirationListener extends KeyExpirationEventMessageListener {

    private final ReservationMapper reservationMapper;
    private final FeignCreditClient creditClient;

    @Autowired
    public RedisKeyExpirationListener(RedisMessageListenerContainer listenerContainer,
            ReservationMapper reservationMapper,
            FeignCreditClient creditClient) {
        super(listenerContainer);
        this.reservationMapper = reservationMapper;
        this.creditClient = creditClient;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String expiredKey = message.toString();
        log.info("Redis key expired: {}", expiredKey);

        // 检查是否是暂离相关的键
        if (expiredKey.startsWith("reservation:temporary_leave:")) {
            try {
                // 提取订单ID
                String orderIdStr = expiredKey.replace("reservation:temporary_leave:", "");
                Long orderId = Long.parseLong(orderIdStr);

                // 查询数据库，确认订单状态
                ReservationOrder order = reservationMapper.selectById(orderId);
                if (order != null && order.getStatus() == ReservationStatus.TEMPORARILY_LEFT.getCode()) {
                    // 订单仍然是暂离状态，标记为违规
                    order.setStatus(ReservationStatus.VIOLATION.getCode());
                    order.setUpdateTime(LocalDateTime.now());
                    reservationMapper.updateById(order);

                    // 调用积分服务：占座不用扣分
                    try {
                        creditClient.processReservationEvent(order.getUserId(), "占座不用", order.getOrderNo());
                        log.info("暂离超过30分钟，已标记违规，userId: {}, orderNo: {}", order.getUserId(), order.getOrderNo());
                    } catch (Exception e) {
                        log.error("调用积分服务失败，userId: {}, orderNo: {}", order.getUserId(), order.getOrderNo(), e);
                    }
                } else {
                    log.info("订单状态已变更，无需处理: orderId={}, status={}", orderId,
                            order != null ? order.getStatus() : "null");
                }
            } catch (NumberFormatException e) {
                log.error("解析订单ID失败: {}", expiredKey, e);
            } catch (Exception e) {
                log.error("处理暂离超时失败: {}", expiredKey, e);
            }
        }
    }
}
