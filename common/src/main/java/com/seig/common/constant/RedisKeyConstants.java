// common/src/main/java/com/seig/common/constant/RedisKeyConstants.java
package com.seig.common.constant;


public class RedisKeyConstants {

    /**
     * 区域座位状态 Hash: SEAT:STATUS:AREA:{areaId} → {seatNumber → status}
     * 示例: SEAT:STATUS:AREA:1 → {"A01":"1", "A02":"3", ...}
     */
    public static final String SEAT_STATUS_BY_AREA = "SEAT:STATUS:AREA:%d";


}