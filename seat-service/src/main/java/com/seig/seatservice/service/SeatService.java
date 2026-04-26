// seat-service/src/main/java/com/seig/seatservice/service/SeatService.java
package com.seig.seatservice.service;

import com.seig.common.domain.dto.CreateSeatRequest;
import com.seig.common.domain.dto.CreateStudyAreaRequest;
import com.seig.common.domain.dto.UpdateSeatRequest;
import com.seig.common.domain.dto.UpdateStudyAreaRequest;
import com.seig.common.domain.po.Seat; // 使用 common 模块的 PO
import com.seig.common.domain.po.StudyArea; // 使用 common 模块的 PO
import com.seig.common.domain.vo.SeatStatusVO; // 使用 common 模块的 VO

import java.time.LocalDate;
import java.util.List;

public interface SeatService {

    /**
     * 查询指定区域的座位状态列表
     * 
     * @param areaId 区域ID
     * @param date   日期 (可选，默认为今天)
     * @return 座位状态列表 (VO)
     */
    List<SeatStatusVO> getSeatStatusListByArea(Long areaId, LocalDate date);

    /**
     * 获取座位详情
     * 
     * @param seatId 座位ID
     * @return 座位详情 (PO)
     */
    Seat getSeatById(Long seatId);

    /**
     * 查询所有可用自习室区域
     * 
     * @param status 状态 (可选，1: 开放, 0: 关闭维护)
     * @return 区域列表 (PO)
     */
    List<StudyArea> getStudyAreas(Integer status);

    /**
     * 更新座位状态
     * 
     * @param seatId    座位ID
     * @param newStatus 新状态 (例如，2:预约未签到, 3:使用中, 4:离座中, 5:维修中, 6:不可用)
     * @return 更新是否成功
     */
    boolean updateSeatStatus(Long seatId, Integer newStatus);

    /**
     * 更新区域信息
     * 
     * @param id      区域ID
     * @param request 更新请求 DTO
     * @return 更新是否成功
     */
    boolean updateStudyArea(Long id, UpdateStudyAreaRequest request);

    /**
     * 创建新区域
     * 
     * @param request 创建请求 DTO
     * @return 创建成功返回 ID，失败返回 null
     */
    Long createStudyArea(CreateStudyAreaRequest request);

    /**
     * 删除区域 (逻辑删除或物理删除)
     * 
     * @param id 区域ID
     * @return 删除是否成功
     */
    boolean deleteStudyArea(Long id);

    /**
     * 更新区域可用座位数
     * 
     * @param areaId 区域ID
     * @param change 变化值（正数增加，负数减少）
     * @return 更新是否成功
     */
    boolean updateAreaAvailableSeats(Long areaId, Integer change);

    /**
     * 根据ID获取区域详情
     * 
     * @param id 区域ID
     * @return 区域详情 (PO)
     */
    StudyArea getStudyAreaById(Long id);

    // --- 新增：座位管理相关方法 ---
    /**
     * 创建新座位
     * 
     * @param request 创建请求 DTO
     * @return 创建成功返回 ID，失败返回 null
     */
    Long createSeat(CreateSeatRequest request);

    /**
     * 根据ID删除座位 (逻辑删除或物理删除)
     * 
     * @param id 座位ID
     * @return 删除是否成功
     */
    boolean deleteSeat(Long id);

    /**
     * 根据ID更新座位信息
     * 
     * @param id      座位ID
     * @param request 更新请求 DTO
     * @return 更新是否成功
     */
    boolean updateSeat(Long id, UpdateSeatRequest request);

    /**
     * 查询座位列表 (支持条件筛选)
     * 
     * @param areaId 区域ID (可选)
     * @param status 座位状态 (可选)
     * @param page   页码 (可选)
     * @param size   每页大小 (可选)
     * @return 座位列表 (PO)
     */
    List<Seat> getSeatList(Long areaId, Integer status, Integer page, Integer size);

    /**
     * 同步座位到ES
     * 
     * @param seatId 座位ID
     */
    void syncSeatToES(Long seatId);

    /**
     * 同步区域到ES
     * 
     * @param areaId 区域ID
     */
    void syncAreaToES(Long areaId);

    /**
     * 同步座位状态到ES
     * 
     * @param seatId 座位ID
     * @param areaId 区域ID
     */
    void syncSeatStatusToES(Long seatId, Long areaId);

    /**
     * 获取座位统计数据
     * 
     * @return 座位统计数据
     */
    com.seig.common.domain.vo.SeatStatisticsVO getSeatStatistics();
}