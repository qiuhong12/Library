package com.seig.common.domain.vo;

import lombok.Data;

@Data
public class UserStatisticsVO {
    private int totalUsers;
    private int activeUsers;
    private int newUsersToday;
    private int usersWithViolations;
    private double averageCreditScore;
}