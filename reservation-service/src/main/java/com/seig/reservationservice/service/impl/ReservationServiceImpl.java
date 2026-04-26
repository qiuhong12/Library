// reservationservice/src/main/java/com/seig/reservationservice/service/impl/ReservationServiceImpl.java
package com.seig.reservationservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.domain.dto.CreateReservationRequest;
import com.seig.common.domain.po.ReservationOrder;
import com.seig.common.domain.po.Seat;
import com.seig.common.domain.po.StudyArea;
import com.seig.common.domain.vo.ReservationListVO;
import com.seig.common.domain.vo.ReservationVO;
import com.seig.common.domain.vo.Result;
import com.seig.common.domain.vo.UserCreditVO;
import com.seig.common.enums.ReservationStatus;
import com.seig.common.enums.SeatStatus;
import com.seig.common.exception.BusinessException;
import com.seig.reservationservice.client.FeignNotificationClient;
import com.seig.reservationservice.client.FeignSeatClient;
import com.seig.reservationservice.client.FeignCreditClient;
import com.seig.reservationservice.mapper.ReservationMapper;
import com.seig.reservationservice.service.ReservationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.apache.shardingsphere.infra.hint.HintManager;

@Slf4j
@Service
public class ReservationServiceImpl implements ReservationService {

    private final ReservationMapper reservationMapper;
    private final FeignSeatClient seatClient;
    private final FeignCreditClient creditClient;
    private final FeignNotificationClient notificationClient;
    private final org.springframework.data.redis.core.StringRedisTemplate stringRedisTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;
    @Value("${reservation.check-in.timeout-minutes:30}")
    private int checkInTimeoutMinutes;

    public ReservationServiceImpl(ReservationMapper reservationMapper,
            FeignSeatClient seatClient,
            FeignCreditClient creditClient,
            FeignNotificationClient notificationClient,
            org.springframework.data.redis.core.StringRedisTemplate stringRedisTemplate) {
        this.reservationMapper = reservationMapper;
        this.seatClient = seatClient;
        this.creditClient = creditClient;
        this.notificationClient = notificationClient;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public Long createReservation(CreateReservationRequest request, Long userId) {
        // 1. 检查用户信用等级
        com.seig.common.domain.vo.UserCreditVO userCreditVO = null;
        try {
            Result<UserCreditVO> result = creditClient.getUserCredit(userId);
            if (result != null && result.getCode() != null && result.getCode() == 200) {
                userCreditVO = result.getData();
            } else {
                throw new BusinessException("获取用户信用等级失败");
            }
        } catch (Exception e) {
            log.error("获取用户信用等级失败", e);
            throw new BusinessException("获取用户信用等级失败");
        }

        // 信用等级为4的用户不可预约
        if (userCreditVO.getLevel() == 4) {
            throw new BusinessException("信用分等级太低，请先提高信用分");
        }

        // 2. 组合预约日期和时间
        LocalDate requestReserveDate = request.getReserveDate();
        LocalDateTime timeOnlyStart = request.getStartTime();
        LocalDateTime timeOnlyEnd = request.getEndTime();

        // 组合日期和时间部分
        LocalDateTime fullStartTime = LocalDateTime.of(
                requestReserveDate.getYear(),
                requestReserveDate.getMonth(),
                requestReserveDate.getDayOfMonth(),
                timeOnlyStart.getHour(),
                timeOnlyStart.getMinute(),
                timeOnlyStart.getSecond());

        LocalDateTime fullEndTime = LocalDateTime.of(
                requestReserveDate.getYear(),
                requestReserveDate.getMonth(),
                requestReserveDate.getDayOfMonth(),
                timeOnlyEnd.getHour(),
                timeOnlyEnd.getMinute(),
                timeOnlyEnd.getSecond());

        // 3. 参数校验
        validateReservationTime(fullStartTime, fullEndTime, userCreditVO.getLevel());

        // 3. 生成订单编号
        String orderNo = "RES" + fullStartTime.toLocalDate().format(DateTimeFormatter.BASIC_ISO_DATE)
                + String.format("%06d", new Random().nextInt(1000000));

        ReservationOrder order = null;
        String lockKey = "reservation:seat:" + request.getSeatId();
        String requestId = java.util.UUID.randomUUID().toString();

        try {
            // 4. 获取Redis分布式锁
            boolean acquired = stringRedisTemplate.opsForValue().setIfAbsent(lockKey, requestId, 10, TimeUnit.SECONDS);
            if (!acquired) {
                throw new BusinessException("座位预约繁忙，请稍后再试");
            }

            // 5. 查询座位详情
            log.info("准备查询座位，seatId={}", request.getSeatId());
            Result<Seat> result = seatClient.getSeatById(request.getSeatId());
            log.info("座位查询结果：{}", result != null ? "成功" : "失败");
            if (result == null || result.getData() == null) {
                throw new BusinessException("座位不存在", "SEAT_NOT_FOUND");
            }
            Seat seat = result.getData();

            // 6. 检查预约时间是否在区域开放时间内
            Result<StudyArea> areaResult = seatClient.getStudyAreaById(seat.getAreaId());
            if (areaResult == null || areaResult.getData() == null) {
                throw new BusinessException("区域不存在");
            }
            StudyArea area = areaResult.getData();

            // 提取预约时间的时分秒部分
            LocalTime reservationStartTime = fullStartTime.toLocalTime();
            LocalTime reservationEndTime = fullEndTime.toLocalTime();

            // 检查预约开始时间是否晚于或等于开放时间
            if (reservationStartTime.isBefore(area.getOpenTime())) {
                throw new BusinessException("预约开始时间早于区域开放时间");
            }

            // 检查预约结束时间是否早于或等于关闭时间
            if (reservationEndTime.isAfter(area.getCloseTime())) {
                throw new BusinessException("预约结束时间晚于区域关闭时间");
            }

            // 7. 检查时段冲突
            if (reservationMapper.existsConflict(
                    request.getSeatId(),
                    fullStartTime,
                    fullEndTime)) {
                throw new BusinessException("该时段已被预约");
            }

            // 7. 使用TransactionTemplate进行编程式事务管理
            TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
            transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            transactionTemplate.setTimeout(30); // 设置30秒超时

            order = transactionTemplate.execute(status -> {
                // 创建订单
                ReservationOrder newOrder = new ReservationOrder();
                newOrder.setOrderNo(orderNo);
                newOrder.setUserId(userId);
                newOrder.setSeatId(request.getSeatId());
                newOrder.setAreaId(seat.getAreaId());
                newOrder.setReserveDate(fullStartTime.toLocalDate().atStartOfDay());
                newOrder.setStartTime(fullStartTime);
                newOrder.setEndTime(fullEndTime);
                newOrder.setStatus(ReservationStatus.PENDING.getCode());
                newOrder.setCreateTime(LocalDateTime.now());
                newOrder.setUpdateTime(LocalDateTime.now());

                reservationMapper.insert(newOrder);
                log.debug("成功创建预约订单，orderId: {}, seatId: {}", newOrder.getId(), request.getSeatId());
                return newOrder;
            });

        } finally {
            // 8. 释放Redis分布式锁
            if (requestId.equals(stringRedisTemplate.opsForValue().get(lockKey))) {
                stringRedisTemplate.delete(lockKey);
            }
        }

        // 9. 不再更新区域可用座位数，因为一个座位会被多个时间段预约导致可用座位数多次删减造成逻辑错误
        // 可用座位数应该只取决于座位表中座位状态为可用的数量

        // 10. 发送预约成功通知
        if (order != null) {
            try {
                // 获取座位和区域信息
                String seatNumber = "";
                String areaName = "";
                Result<Seat> seatResult = seatClient.getSeatById(order.getSeatId());
                if (seatResult != null && seatResult.getData() != null) {
                    Seat seat = seatResult.getData();
                    seatNumber = seat.getSeatNumber();
                    Result<StudyArea> areaResult = seatClient.getStudyAreaById(seat.getAreaId());
                    if (areaResult != null && areaResult.getData() != null) {
                        areaName = areaResult.getData().getAreaName();
                    }
                }

                // 格式化日期和时间
                String reserveDate = order.getReserveDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                String startTime = order.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm"));
                String endTime = order.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm"));

                // 发送通知
                notificationClient.sendReservationSuccessNotification(
                        userId,
                        order.getId(),
                        seatNumber,
                        areaName,
                        reserveDate,
                        startTime,
                        endTime);
                log.info("预约成功通知已发送，userId: {}, reservationId: {}", userId, order.getId());
            } catch (Exception e) {
                log.error("发送预约成功通知失败，userId: {}, reservationId: {}", userId, order.getId(), e);
            }
        }

        return order != null ? order.getId() : null;
    }

    @Override
    public com.baomidou.mybatisplus.core.metadata.IPage<ReservationListVO> getMyReservations(Long userId,
            Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<ReservationOrder> query = new LambdaQueryWrapper<ReservationOrder>()
                .eq(ReservationOrder::getUserId, userId)
                .orderByDesc(ReservationOrder::getReserveDate)
                .orderByDesc(ReservationOrder::getStartTime);

        com.baomidou.mybatisplus.core.metadata.IPage<ReservationOrder> page = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                pageNum, pageSize);
        com.baomidou.mybatisplus.core.metadata.IPage<ReservationOrder> result = reservationMapper.selectPage(page,
                query);

        // 创建新的IPage对象，包含转换后的数据
        com.baomidou.mybatisplus.core.metadata.IPage<ReservationListVO> pageResult = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>();
        pageResult.setRecords(result.getRecords().stream()
                .map(this::enrichSeatInfoToListVO) // 关联查询 seatNumber
                .collect(java.util.stream.Collectors.toList()));
        pageResult.setTotal(result.getTotal());
        pageResult.setSize(result.getSize());
        pageResult.setCurrent(result.getCurrent());
        pageResult.setPages(result.getPages());

        return pageResult;
    }

    // ========== 新增：列表项关联查询 seatNumber 和 areaName ==========
    private ReservationListVO enrichSeatInfoToListVO(ReservationOrder order) {
        ReservationListVO vo = new ReservationListVO();
        BeanUtils.copyProperties(order, vo); // 复制 id, orderNo, seatId 等

        // 关联查询 seatNumber 和 areaName
        try {
            Result<Seat> result = seatClient.getSeatById(order.getSeatId());
            Seat seat = result.getData();
            if (seat != null) {
                vo.setSeatNumber(seat.getSeatNumber());
                // 关联查询 areaName
                try {
                    Result<StudyArea> areaResult = seatClient.getStudyAreaById(seat.getAreaId());
                    StudyArea area = areaResult.getData();
                    if (area != null) {
                        vo.setAreaName(area.getAreaName());
                    }
                } catch (Exception e) {
                    log.warn("查询区域名称失败, areaId={}", seat.getAreaId(), e);
                    // 降级：areaName 为 null，前端显示空字符串
                }
            }
        } catch (Exception e) {
            log.warn("查询座位编号失败, seatId={}", order.getSeatId(), e);
            // 降级：seatNumber 为 null，前端显示 seatId
        }

        vo.setStatusCode(order.getStatus());
        vo.setStatusDesc(ReservationStatus.getByCode(order.getStatus()).getDesc());
        return vo;
    }

    @Override
    @Transactional
    public void checkIn(Long reservationId, Long userId) {
        ReservationOrder order = getValidOrder(reservationId, userId);
        if (order.getStatus() != ReservationStatus.PENDING.getCode()) {
            throw new BusinessException("仅待签到订单可签到");
        }

        // 使用系统默认时区获取当前时间
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalDate reserveDate = order.getReserveDate().toLocalDate();

        // 打印详细的时间信息，方便排查问题
        log.info("签到时间检查：");
        log.info("当前时间：{}", now);
        log.info("当前日期：{}", today);
        log.info("预约日期(reserveDate)：{}", order.getReserveDate());
        log.info("预约日期(toLocalDate)：{}", reserveDate);
        log.info("预约开始时间：{}", order.getStartTime());
        log.info("日期是否匹配：{}", today.equals(reserveDate));

        // 1. 校验年月日是否匹配
        if (!today.equals(reserveDate)) {
            throw new BusinessException("预约日期与今天不匹配");
        }

        // 2. 计算签到时间与预约开始时间的差值（只比较时间部分）
        int nowHour = now.getHour();
        int nowMinute = now.getMinute();
        int startHour = order.getStartTime().getHour();
        int startMinute = order.getStartTime().getMinute();

        // 计算时间差（分钟）
        long minutesDiff = (nowHour - startHour) * 60 + (nowMinute - startMinute);
        log.info("签到时间与预约开始时间的差值：{}分钟", minutesDiff);

        // 3. 根据差值计算积分
        int creditPoints = 0;
        String checkinType = "";
        if (minutesDiff <= 0) {
            // 提前签到或准时签到：+7分
            creditPoints = 7;
            checkinType = "提前签到";
        } else if (minutesDiff > 0 && minutesDiff <= 10) {
            // 迟到0-10分钟：+3分
            creditPoints = 3;
            checkinType = "迟到";
        } else if (minutesDiff > 10 && minutesDiff <= 30) {
            // 迟到10-30分钟：不加分
            creditPoints = 0;
            checkinType = "";
        } else if (minutesDiff > 30) {
            // 迟到超30分钟：视为爽约
            throw new BusinessException("签到时间超过预约开始时间30分钟，视为爽约");
        }

        // 4. 检查连续7天按时签到（这里暂时保留，实际业务中可能需要调整连续签到的定义）
        // 注意：由于现在迟到0-10分钟不再视为按时签到，连续签到的逻辑可能需要重新定义
        // if (Math.abs(minutesDiff) <= 10) {
        // boolean hasContinuousCheckin = checkContinuousCheckin(userId);
        // if (hasContinuousCheckin) {
        // // 连续7天按时签到，额外奖励10分
        // creditPoints += 10;
        // checkinType = "continuous_checkin_bonus";
        // }
        // }

        // 5. 更新订单
        order.setActualStartTime(now);
        order.setStatus(ReservationStatus.CHECKED_IN.getCode());
        order.setUpdateTime(now);
        reservationMapper.updateById(order);

        // 6. 调用积分服务（只有加分的情况才调用）
        if (creditPoints > 0 && !checkinType.isEmpty()) {
            try {
                creditClient.processReservationEvent(userId, checkinType, order.getOrderNo());
                log.info("签到成功，已处理积分，userId: {}, orderNo: {}, points: {}", userId, order.getOrderNo(), creditPoints);
            } catch (Exception e) {
                log.error("调用积分服务失败，userId: {}, orderNo: {}", userId, order.getOrderNo(), e);
            }
        }

        // 7. 发送签到成功通知
        try {
            // 获取座位和区域信息
            String seatNumber = "";
            String areaName = "";
            Result<Seat> seatResult = seatClient.getSeatById(order.getSeatId());
            if (seatResult != null && seatResult.getData() != null) {
                Seat seat = seatResult.getData();
                seatNumber = seat.getSeatNumber();
                Result<StudyArea> areaResult = seatClient.getStudyAreaById(seat.getAreaId());
                if (areaResult != null && areaResult.getData() != null) {
                    areaName = areaResult.getData().getAreaName();
                }
            }

            // 计算预约时长
            long durationMinutes = java.time.Duration.between(order.getStartTime(), order.getEndTime()).toMinutes();
            long durationHours = durationMinutes / 60;
            long durationRemainingMinutes = durationMinutes % 60;
            String reservationDuration = String.format("%d小时%d分钟", durationHours, durationRemainingMinutes);

            // 格式化结束时间（只显示时分钟部分）
            String endTime = order.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm"));

            // 发送通知
            notificationClient.sendCheckinSuccessNotification(
                    userId,
                    order.getId(),
                    seatNumber,
                    areaName,
                    reservationDuration,
                    endTime,
                    creditPoints);
            log.info("签到成功通知已发送，userId: {}, reservationId: {}", userId, order.getId());
        } catch (Exception e) {
            log.error("发送签到成功通知失败，userId: {}, reservationId: {}", userId, order.getId(), e);
        }

        // 8. 设置预约结束时间提醒（提前15分钟）
        try {
            LocalDateTime reminderTime = order.getEndTime().minusMinutes(15);
            if (reminderTime.isAfter(now)) {
                // 计算延迟时间（毫秒）
                long delayMs = java.time.Duration.between(now, reminderTime).toMillis();

                // 使用ScheduledExecutorService设置定时任务
                java.util.concurrent.ScheduledExecutorService executorService = java.util.concurrent.Executors
                        .newSingleThreadScheduledExecutor();
                executorService.schedule(() -> {
                    try {
                        // 获取座位信息
                        String seatNumber = "";
                        Result<Seat> seatResult = seatClient.getSeatById(order.getSeatId());
                        if (seatResult != null && seatResult.getData() != null) {
                            seatNumber = seatResult.getData().getSeatNumber();
                        }

                        // 格式化结束时间
                        String endTime = order.getEndTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

                        // 发送提醒
                        notificationClient.sendEndTimeReminder(
                                userId,
                                order.getId(),
                                seatNumber,
                                endTime);
                        log.info("预约结束时间提醒已发送，userId: {}, reservationId: {}", userId, order.getId());
                    } catch (Exception e) {
                        log.error("发送预约结束时间提醒失败，userId: {}, reservationId: {}", userId, order.getId(), e);
                    } finally {
                        // 任务完成后关闭线程池，防止内存泄漏
                        executorService.shutdown();
                    }
                }, delayMs, java.util.concurrent.TimeUnit.MILLISECONDS);

                log.info("预约结束时间提醒已设置，userId: {}, reservationId: {}, reminderTime: {}", userId, order.getId(),
                        reminderTime);
            }
        } catch (Exception e) {
            log.error("设置预约结束时间提醒失败，userId: {}, reservationId: {}", userId, order.getId(), e);
        }
    }

    // 检查用户是否连续7天按时签到
    private boolean checkContinuousCheckin(Long userId) {
        try {
            LocalDate today = LocalDate.now();
            LocalDate sevenDaysAgo = today.minusDays(6); // 包括今天共7天

            // 查询这7天内的签到记录
            List<ReservationOrder> orders = reservationMapper.selectList(
                    new LambdaQueryWrapper<ReservationOrder>()
                            .eq(ReservationOrder::getUserId, userId)
                            .eq(ReservationOrder::getStatus, ReservationStatus.CHECKED_IN.getCode())
                            .ge(ReservationOrder::getReserveDate, sevenDaysAgo.atStartOfDay())
                            .le(ReservationOrder::getReserveDate, today.atStartOfDay()));

            // 检查是否每天都有签到记录
            if (orders.size() < 7) {
                return false;
            }

            // 检查是否每天都按时签到（±10分钟内）
            for (ReservationOrder order : orders) {
                if (order.getActualStartTime() != null) {
                    long minutesDiff = java.time.Duration.between(order.getStartTime(), order.getActualStartTime())
                            .toMinutes();
                    if (Math.abs(minutesDiff) > 10) {
                        return false;
                    }
                } else {
                    return false;
                }
            }

            return true;
        } catch (Exception e) {
            log.error("检查连续签到失败，userId: {}", userId, e);
            return false;
        }
    }

    @Override
    @Transactional
    public void leave(Long reservationId, Long userId) {
        ReservationOrder order = getValidOrder(reservationId, userId);
        if (order.getStatus() != ReservationStatus.CHECKED_IN.getCode()) {
            throw new BusinessException("仅使用中订单可离座");
        }

        LocalDateTime now = LocalDateTime.now();

        // 检查当前时间是否小于结束时间且剩余时间大于1小时
        if (now.isBefore(order.getEndTime())) {
            long remainingMinutes = java.time.Duration.between(now, order.getEndTime()).toMinutes();
            if (remainingMinutes > 60) {
                // 剩余时间大于1小时，触发占座不用扣分
                try {
                    creditClient.processReservationEvent(userId, "occupy_seat", order.getOrderNo());
                    log.info("离座时剩余时间大于1小时，已扣减积分，userId: {}, orderNo: {}", userId, order.getOrderNo());
                } catch (Exception e) {
                    log.error("调用积分服务失败，userId: {}, orderNo: {}", userId, order.getOrderNo(), e);
                }
            }
        }

        // 更新订单
        order.setActualEndTime(now);
        order.setStatus(ReservationStatus.COMPLETED.getCode());
        order.setUpdateTime(now);
        reservationMapper.updateById(order);
    }

    @Override
    @Transactional
    public void temporarilyLeave(Long reservationId, Long userId) {
        ReservationOrder order = getValidOrder(reservationId, userId);
        if (order.getStatus() != ReservationStatus.CHECKED_IN.getCode()) {
            throw new BusinessException("仅使用中订单可暂离");
        }

        // 更新订单状态为暂离
        order.setStatus(ReservationStatus.TEMPORARILY_LEFT.getCode());
        order.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(order);

        // 设置Redis键，30分钟过期
        String key = "reservation:temporary_leave:" + reservationId;
        stringRedisTemplate.opsForValue().set(key, "", 30, java.util.concurrent.TimeUnit.MINUTES);
        log.info("已设置暂离Redis键，key: {}, 过期时间: 30分钟", key);
    }

    @Override
    @Transactional
    public void returnToUse(Long reservationId, Long userId) {
        ReservationOrder order = getValidOrder(reservationId, userId);
        if (order.getStatus() != ReservationStatus.TEMPORARILY_LEFT.getCode()) {
            throw new BusinessException("仅暂离订单可返回续用");
        }

        // 删除Redis键
        String key = "reservation:temporary_leave:" + reservationId;
        stringRedisTemplate.delete(key);
        log.info("已删除暂离Redis键，key: {}", key);

        // 检查暂离时间是否超过30分钟
        LocalDateTime now = LocalDateTime.now();
        if (order.getUpdateTime().plusMinutes(30).isBefore(now)) {
            // 暂离时间超过30分钟，视为违规
            order.setStatus(ReservationStatus.VIOLATION.getCode());
            // 调用积分服务：占座不用扣分
            try {
                creditClient.processReservationEvent(userId, "occupy_seat", order.getOrderNo());
                log.info("暂离超过30分钟，已标记违规，userId: {}, orderNo: {}", userId, order.getOrderNo());
            } catch (Exception e) {
                log.error("调用积分服务失败，userId: {}, orderNo: {}", userId, order.getOrderNo(), e);
            }
        } else {
            // 暂离时间未超过30分钟，恢复使用中状态
            order.setStatus(ReservationStatus.CHECKED_IN.getCode());
        }
        order.setUpdateTime(now);
        reservationMapper.updateById(order);
    }

    @Override
    @Transactional
    public void cancel(Long reservationId, Long userId) {
        ReservationOrder order = getValidOrder(reservationId, userId);
        if (order.getStatus() != ReservationStatus.PENDING.getCode()) {
            throw new BusinessException("仅待签到订单可取消");
        }

        // 更新订单
        order.setStatus(ReservationStatus.CANCELLED.getCode());
        order.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(order);
    }

    @Override
    @Transactional
    public void markViolation(Long reservationId, Long ruleId) {
        try (HintManager hintManager = HintManager.getInstance()) {
            // 强制走主库
            hintManager.setWriteRouteOnly();
            ReservationOrder order = reservationMapper.selectById(reservationId);
            if (order == null) {
                throw new BusinessException("订单不存在");
            }

            // 不更新座位状态，座位仍保持原状态
            order.setStatus(ReservationStatus.VIOLATION.getCode());
            order.setUpdateTime(LocalDateTime.now());
            reservationMapper.updateById(order);

            // 调用积分服务：基于规则的违规扣分
            try {
                creditClient.processReservationEvent(order.getUserId(), "rule_" + ruleId, order.getOrderNo());
                log.info("基于规则标记违规成功，规则ID: {}, 已扣减积分，userId: {}, orderNo: {}", ruleId, order.getUserId(),
                        order.getOrderNo());
            } catch (Exception e) {
                log.error("调用积分服务失败，规则ID: {}, userId: {}, orderNo: {}", ruleId, order.getUserId(), order.getOrderNo(),
                        e);
            }
        }
    }

    @Transactional
    @Override
    public void releaseViolationSeat(Long reservationId) {
        ReservationOrder order = reservationMapper.selectById(reservationId);
        if (order == null || order.getStatus() != ReservationStatus.VIOLATION.getCode()) {
            throw new BusinessException("仅违规订单可释放");
        }

        // 订单状态可保留 VIOLATION 或改为 COMPLETED（按业务需求）
        // 此处保留 VIOLATION 作为审计记录
        order.setActualEndTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        reservationMapper.updateById(order);
    }

    @Override
    public List<ReservationListVO> getAllReservations(Integer pageNum, Integer pageSize, Integer status, String date) {
        LambdaQueryWrapper<ReservationOrder> query = new LambdaQueryWrapper<ReservationOrder>()
                .orderByDesc(ReservationOrder::getReserveDate)
                .orderByDesc(ReservationOrder::getStartTime);

        // 添加状态筛选
        if (status != null) {
            query.eq(ReservationOrder::getStatus, status);
        }

        // 添加日期筛选
        if (date != null && !date.isEmpty()) {
            try {
                LocalDate filterDate = LocalDate.parse(date);
                query.eq(ReservationOrder::getReserveDate, filterDate);
            } catch (Exception e) {
                log.warn("日期格式错误: {}", date, e);
            }
        }

        IPage<ReservationOrder> page = new Page<>(pageNum, pageSize);
        IPage<ReservationOrder> result = reservationMapper.selectPage(page, query);

        return result.getRecords().stream()
                .map(this::enrichSeatInfoToListVO) // 关联查询 seatNumber
                .collect(Collectors.toList());
    }

    // ========== 私有方法 ==========
    private void validateReservationTime(LocalDateTime startTime, LocalDateTime endTime, Integer userLevel) {
        LocalDateTime now = LocalDateTime.now();
        // 预约日期不能早于今天
        if (startTime.toLocalDate().isBefore(now.toLocalDate())) {
            throw new BusinessException("预约日期不能早于今天");
        }
        // 只能预约当前日期的七天内
        LocalDate sevenDaysLater = now.toLocalDate().plusDays(7);
        if (startTime.toLocalDate().isAfter(sevenDaysLater)) {
            throw new BusinessException("只能预约当前日期七天内的座位");
        }
        // 今天预约需在30分钟后
        if (startTime.toLocalDate().isEqual(now.toLocalDate()) &&
                startTime.isBefore(now.plusMinutes(30))) {
            throw new BusinessException("今日预约需提前30分钟");
        }
        if (endTime.isBefore(startTime.plusMinutes(30))) {
            throw new BusinessException("预约时长至少30分钟");
        }

        // 计算预约时长（小时）
        long durationHours = java.time.Duration.between(startTime, endTime).toHours();

        // 检查是否是周末
        java.time.DayOfWeek dayOfWeek = startTime.getDayOfWeek();
        boolean isWeekend = dayOfWeek == java.time.DayOfWeek.SATURDAY || dayOfWeek == java.time.DayOfWeek.SUNDAY;

        // 根据信用等级和是否是周末确定最大预约时长
        int maxHours;
        if (userLevel == 1) {
            // 信用等级为1的用户，工作日最多8小时，周末最多6小时
            maxHours = isWeekend ? 6 : 8;
        } else {
            // 其他用户，工作日最多6小时，周末最多4小时
            maxHours = isWeekend ? 4 : 6;
        }

        if (durationHours > maxHours) {
            String dayType = isWeekend ? "周末" : "工作日";
            throw new BusinessException(dayType + "预约时长不能超过" + maxHours + "小时");
        }
    }

    private ReservationOrder getValidOrder(Long reservationId, Long userId) {
        try (HintManager hintManager = HintManager.getInstance()) {
            // 强制走主库
            hintManager.setWriteRouteOnly();
            ReservationOrder order = reservationMapper.selectById(reservationId);
            if (order == null || !order.getUserId().equals(userId)) {
                throw new BusinessException("订单不存在或无权限");
            }
            return order;
        }
    }

    @Override
    public ReservationVO getReservationById(Long id, Long userId) {
        try (HintManager hintManager = HintManager.getInstance()) {
            // 强制走主库
            hintManager.setWriteRouteOnly();
            ReservationOrder order = reservationMapper.selectById(id);
            if (order == null || !order.getUserId().equals(userId)) {
                throw new BusinessException("订单不存在", "ORDER_NOT_FOUND");
            }

            return enrichSeatInfoToDetailVO(order);
        }
    }

    @Override
    public ReservationVO getReservationByIdForAdmin(Long id, Long adminId) {
        try (HintManager hintManager = HintManager.getInstance()) {
            // 强制走主库
            hintManager.setWriteRouteOnly();
            ReservationOrder order = reservationMapper.selectById(id);
            if (order == null) {
                throw new BusinessException("订单不存在", "ORDER_NOT_FOUND");
            }

            return enrichSeatInfoToDetailVO(order);
        }
    }

    // ========== 私有方法：详情页 VO 填充 seatNumber ==========
    private ReservationVO enrichSeatInfoToDetailVO(ReservationOrder order) {
        ReservationVO vo = new ReservationVO();
        BeanUtils.copyProperties(order, vo); // 复制所有同名字段（id, orderNo, seatId...）

        // 关联查询 seatNumber 和 areaName
        try {
            Result<Seat> result = seatClient.getSeatById(order.getSeatId());
            Seat seat = result.getData();
            if (seat != null) {
                vo.setSeatNumber(seat.getSeatNumber()); // 填充座位编号（如 "A01"）
                // 关联查询 areaName
                try {
                    Result<StudyArea> areaResult = seatClient.getStudyAreaById(seat.getAreaId());
                    StudyArea area = areaResult.getData();
                    if (area != null) {
                        vo.setAreaName(area.getAreaName());
                    }
                } catch (Exception e) {
                    log.warn("查询区域名称失败, areaId={}", seat.getAreaId(), e);
                    // 降级：areaName 为 null，前端显示空字符串
                }
            }
        } catch (Exception e) {
            log.warn("查询座位详情失败, seatId={}", order.getSeatId(), e);
            // 降级：seatNumber 为 null，前端可显示 seatId
        }

        // 填充状态描述
        vo.setStatusDesc(ReservationStatus.getByCode(order.getStatus()).getDesc());

        return vo;
    }

    @Override
    public List<Long> getUsersWithValidReservationsInArea(Long areaId) {
        LambdaQueryWrapper<ReservationOrder> query = new LambdaQueryWrapper<ReservationOrder>()
                .eq(ReservationOrder::getAreaId, areaId)
                .in(ReservationOrder::getStatus,
                        ReservationStatus.PENDING.getCode(),
                        ReservationStatus.CHECKED_IN.getCode(),
                        ReservationStatus.TEMPORARILY_LEFT.getCode())
                .select(ReservationOrder::getUserId);

        List<ReservationOrder> orders = reservationMapper.selectList(query);
        return orders.stream()
                .map(ReservationOrder::getUserId)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    public com.seig.common.domain.vo.ReservationStatisticsVO getReservationStatistics() {
        return getReservationStatisticsByDateRange(null, null);
    }

    @Override
    public com.seig.common.domain.vo.ReservationStatisticsVO getReservationStatisticsByDateRange(String startDate,
            String endDate) {
        com.seig.common.domain.vo.ReservationStatisticsVO statisticsVO = new com.seig.common.domain.vo.ReservationStatisticsVO();

        // 构建查询条件
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ReservationOrder> queryWrapper = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();

        if (startDate != null && !startDate.isEmpty()) {
            try {
                java.time.LocalDate start = java.time.LocalDate.parse(startDate);
                queryWrapper.ge("reserve_date", start.atStartOfDay());
            } catch (Exception e) {
                log.warn("开始日期格式错误: {}", startDate, e);
            }
        }

        if (endDate != null && !endDate.isEmpty()) {
            try {
                java.time.LocalDate end = java.time.LocalDate.parse(endDate);
                queryWrapper.le("reserve_date", end.plusDays(1).atStartOfDay().minusSeconds(1));
            } catch (Exception e) {
                log.warn("结束日期格式错误: {}", endDate, e);
            }
        }

        // 总预约数
        long totalReservations = reservationMapper.selectCount(queryWrapper);
        statisticsVO.setTotalReservations((int) totalReservations);

        // 已完成预约数
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ReservationOrder> completedQuery = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        if (startDate != null && !startDate.isEmpty()) {
            try {
                java.time.LocalDate start = java.time.LocalDate.parse(startDate);
                completedQuery.ge("reserve_date", start.atStartOfDay());
            } catch (Exception e) {
                log.warn("开始日期格式错误: {}", startDate, e);
            }
        }
        if (endDate != null && !endDate.isEmpty()) {
            try {
                java.time.LocalDate end = java.time.LocalDate.parse(endDate);
                completedQuery.le("reserve_date", end.plusDays(1).atStartOfDay().minusSeconds(1));
            } catch (Exception e) {
                log.warn("结束日期格式错误: {}", endDate, e);
            }
        }
        completedQuery.eq("status", ReservationStatus.COMPLETED.getCode());
        long completedReservations = reservationMapper.selectCount(completedQuery);
        statisticsVO.setCompletedReservations((int) completedReservations);

        // 已取消预约数
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ReservationOrder> cancelledQuery = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        if (startDate != null && !startDate.isEmpty()) {
            try {
                java.time.LocalDate start = java.time.LocalDate.parse(startDate);
                cancelledQuery.ge("reserve_date", start.atStartOfDay());
            } catch (Exception e) {
                log.warn("开始日期格式错误: {}", startDate, e);
            }
        }
        if (endDate != null && !endDate.isEmpty()) {
            try {
                java.time.LocalDate end = java.time.LocalDate.parse(endDate);
                cancelledQuery.le("reserve_date", end.plusDays(1).atStartOfDay().minusSeconds(1));
            } catch (Exception e) {
                log.warn("结束日期格式错误: {}", endDate, e);
            }
        }
        cancelledQuery.eq("status", ReservationStatus.CANCELLED.getCode());
        long cancelledReservations = reservationMapper.selectCount(cancelledQuery);
        statisticsVO.setCancelledReservations((int) cancelledReservations);

        // 违规预约数
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ReservationOrder> violationQuery = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        if (startDate != null && !startDate.isEmpty()) {
            try {
                java.time.LocalDate start = java.time.LocalDate.parse(startDate);
                violationQuery.ge("reserve_date", start.atStartOfDay());
            } catch (Exception e) {
                log.warn("开始日期格式错误: {}", startDate, e);
            }
        }
        if (endDate != null && !endDate.isEmpty()) {
            try {
                java.time.LocalDate end = java.time.LocalDate.parse(endDate);
                violationQuery.le("reserve_date", end.plusDays(1).atStartOfDay().minusSeconds(1));
            } catch (Exception e) {
                log.warn("结束日期格式错误: {}", endDate, e);
            }
        }
        violationQuery.eq("status", ReservationStatus.VIOLATION.getCode());
        long violationReservations = reservationMapper.selectCount(violationQuery);
        statisticsVO.setViolationReservations((int) violationReservations);

        // 完成率
        double completionRate = totalReservations > 0 ? (double) completedReservations / totalReservations * 100 : 0;
        statisticsVO.setCompletionRate(completionRate);

        // 每日预约数（最近7天）
        java.util.List<com.seig.common.domain.vo.ReservationStatisticsVO.DailyReservationVO> dailyReservations = new java.util.ArrayList<>();
        java.time.LocalDate today = java.time.LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            java.time.LocalDate date = today.minusDays(i);
            com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ReservationOrder> dailyQuery = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
            dailyQuery.ge("reserve_date", date.atStartOfDay());
            dailyQuery.lt("reserve_date", date.plusDays(1).atStartOfDay());
            long count = reservationMapper.selectCount(dailyQuery);
            com.seig.common.domain.vo.ReservationStatisticsVO.DailyReservationVO dailyVO = new com.seig.common.domain.vo.ReservationStatisticsVO.DailyReservationVO();
            dailyVO.setDate(date.toString());
            dailyVO.setReservationCount((int) count);
            dailyReservations.add(dailyVO);
        }
        statisticsVO.setDailyReservations(dailyReservations);

        return statisticsVO;
    }

    @Override
    public int getCurrentOccupancy() {
        // 查询状态为使用中的预约订单数量
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ReservationOrder> queryWrapper = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        queryWrapper.eq("status", ReservationStatus.CHECKED_IN.getCode());
        long count = reservationMapper.selectCount(queryWrapper);
        return (int) Math.min(count, Integer.MAX_VALUE);
    }
}