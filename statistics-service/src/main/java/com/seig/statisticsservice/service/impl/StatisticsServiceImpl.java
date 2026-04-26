package com.seig.statisticsservice.service.impl;

import com.seig.common.domain.vo.StatisticsVO;
import com.seig.common.domain.vo.SeatStatisticsVO;
import com.seig.common.domain.vo.ReservationStatisticsVO;
import com.seig.common.domain.vo.UserStatisticsVO;
import com.seig.common.domain.vo.Result;
import com.seig.statisticsservice.service.StatisticsService;
import com.seig.statisticsservice.client.FeignSeatClient;
import com.seig.statisticsservice.client.FeignReservationClient;
import com.seig.statisticsservice.client.FeignUserClient;
import com.seig.statisticsservice.client.FeignFeedbackClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class StatisticsServiceImpl implements StatisticsService {

    @Autowired
    private FeignSeatClient seatClient;

    @Autowired
    private FeignReservationClient reservationClient;

    @Autowired
    private FeignUserClient userClient;

    @Autowired
    private FeignFeedbackClient feedbackClient;

    @Override
    public StatisticsVO getSystemStatistics() {
        StatisticsVO statisticsVO = new StatisticsVO();

        // 获取座位统计数据
        try {
            Result<SeatStatisticsVO> seatResult = seatClient.getSeatStatistics();
            if (seatResult != null && seatResult.getCode() != null && seatResult.getCode() == 200) {
                statisticsVO.setSeatStatistics(seatResult.getData());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 获取预约统计数据
        try {
            Result<ReservationStatisticsVO> reservationResult = reservationClient.getReservationStatistics();
            if (reservationResult != null && reservationResult.getCode() != null
                    && reservationResult.getCode() == 200) {
                statisticsVO.setReservationStatistics(reservationResult.getData());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 获取用户统计数据
        try {
            Result<UserStatisticsVO> userResult = userClient.getUserStatistics();
            if (userResult != null && userResult.getCode() != null && userResult.getCode() == 200) {
                statisticsVO.setUserStatistics(userResult.getData());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 获取当前在座人数
        try {
            Result<Integer> occupancyResult = reservationClient.getCurrentOccupancy();
            if (occupancyResult != null && occupancyResult.getCode() != null && occupancyResult.getCode() == 200) {
                statisticsVO.setCurrentOccupancy(occupancyResult.getData());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 获取待处理咨询投诉数量
        try {
            Result<Long> feedbackResult = feedbackClient.getPendingFeedbackCount();
            if (feedbackResult != null && feedbackResult.getCode() != null && feedbackResult.getCode() == 200) {
                statisticsVO.setPendingFeedbackCount(feedbackResult.getData().intValue());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return statisticsVO;
    }

    @Override
    public SeatStatisticsVO getSeatStatistics() {
        try {
            Result<SeatStatisticsVO> result = seatClient.getSeatStatistics();
            if (result != null && result.getCode() != null && result.getCode() == 200) {
                return result.getData();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new SeatStatisticsVO();
    }

    @Override
    public ReservationStatisticsVO getReservationStatistics() {
        try {
            Result<ReservationStatisticsVO> result = reservationClient.getReservationStatistics();
            if (result != null && result.getCode() != null && result.getCode() == 200) {
                return result.getData();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new ReservationStatisticsVO();
    }

    @Override
    public UserStatisticsVO getUserStatistics() {
        try {
            Result<UserStatisticsVO> result = userClient.getUserStatistics();
            if (result != null && result.getCode() != null && result.getCode() == 200) {
                return result.getData();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new UserStatisticsVO();
    }

    @Override
    public ReservationStatisticsVO getReservationStatisticsByDateRange(String startDate, String endDate) {
        try {
            Result<ReservationStatisticsVO> result = reservationClient.getReservationStatisticsByDateRange(startDate,
                    endDate);
            if (result != null && result.getCode() != null && result.getCode() == 200) {
                return result.getData();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new ReservationStatisticsVO();
    }
}