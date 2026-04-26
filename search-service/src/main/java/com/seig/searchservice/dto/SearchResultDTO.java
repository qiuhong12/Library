package com.seig.searchservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 搜索结果DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchResultDTO {

    /**
     * 结果ID
     */
    private Long id;

    /**
     * 结果类型：区域/座位
     */
    private String type;

    /**
     * 结果名称
     */
    private String name;

    /**
     * 结果详情
     */
    private String detail;

    /**
     * 区域ID（如果是座位结果）
     */
    private Long areaId;

    /**
     * 座位ID（如果是座位结果）
     */
    private Long seatId;

    /**
     * 座位编号（如果是座位结果）
     */
    private String seatNumber;

    /**
     * 座位类型（如果是座位结果）
     */
    private String seatType;

    /**
     * 座位状态（如果是座位结果）
     */
    private String seatStatus;

    /**
     * 区域名称（如果是座位结果）
     */
    private String areaName;

}
