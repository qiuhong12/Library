package com.seig.common.domain.vo;

import lombok.Data;

@Data
public class SeatStatisticsVO {
    private int totalSeats;
    private int availableSeats;
    private int occupiedSeats;
    private int maintenanceSeats;
    private double utilizationRate;
}