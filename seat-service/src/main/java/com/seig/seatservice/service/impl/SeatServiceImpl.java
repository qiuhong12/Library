// seat-service/src/main/java/com/seig/seatservice/service/impl/SeatServiceImpl.java
package com.seig.seatservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.constant.RedisKeyConstants;
import com.seig.common.domain.dto.CreateSeatRequest;
import com.seig.common.domain.dto.CreateStudyAreaRequest;
import com.seig.common.domain.dto.UpdateSeatRequest;
import com.seig.common.domain.dto.UpdateStudyAreaRequest;
import com.seig.common.domain.po.Seat;
import com.seig.common.domain.po.StudyArea;
import com.seig.common.domain.vo.SeatStatusVO;
import com.seig.common.exception.BusinessException;
import com.seig.seatservice.client.SearchServiceClient;
import com.seig.seatservice.mapper.SeatMapper;
import com.seig.seatservice.mapper.StudyAreaMapper;
import com.seig.seatservice.service.SeatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.apache.shardingsphere.infra.hint.HintManager;

@Slf4j
@Service
public class SeatServiceImpl implements SeatService {

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private StudyAreaMapper studyAreaMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private SearchServiceClient searchServiceClient;

    // ========== 1. 【核心】查询区域座位状态（走 Redis，减 DB 压力） ==========
    @Override
    public List<SeatStatusVO> getSeatStatusListByArea(Long areaId, LocalDate date) {
        if (date == null) {
            date = LocalDate.now();
        }

        // 1. 直接读 Redis Hash
        String hashKey = String.format(RedisKeyConstants.SEAT_STATUS_BY_AREA, areaId);
        HashOperations<String, Object, Object> hashOps = stringRedisTemplate.opsForHash();
        Map<Object, Object> cachedMap = hashOps.entries(hashKey);

        // 缓存命中 → 构建轻量 VO（仅 seatNumber + status）
        if (cachedMap != null && !cachedMap.isEmpty()) {
            // 这里需要从数据库获取完整的座位信息，因为Redis中只存储了seatNumber和status
            QueryWrapper<Seat> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("area_id", areaId);
            List<Seat> seats = seatMapper.selectList(queryWrapper);

            Map<String, Seat> seatMap = seats.stream()
                    .collect(Collectors.toMap(Seat::getSeatNumber, seat -> seat));

            return cachedMap.entrySet().stream()
                    .map(entry -> {
                        SeatStatusVO vo = new SeatStatusVO();
                        vo.setSeatNumber(entry.getKey().toString());
                        vo.setStatus(Integer.parseInt(entry.getValue().toString()));

                        // 设置id和type字段
                        Seat seat = seatMap.get(entry.getKey().toString());
                        if (seat != null) {
                            vo.setId(seat.getId());
                            vo.setType(seat.getType());
                        }
                        return vo;
                    })
                    .collect(Collectors.toList());
        }

        // 2. 缓存未命中 → 查 DB 并回填（兜底）
        QueryWrapper<Seat> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("area_id", areaId);
        List<Seat> seats = seatMapper.selectList(queryWrapper);

        if (!seats.isEmpty()) {
            // 构建 seatNumber → status 映射
            Map<String, String> statusMap = seats.stream()
                    .collect(Collectors.toMap(
                            Seat::getSeatNumber,
                            seat -> String.valueOf(seat.getStatus())));
            // 回填 Redis（不设过期，靠写操作实时更新）
            hashOps.putAll(hashKey, statusMap);
        }

        // 返回轻量 VO（即使 seats 为空也返回空列表）
        return seats.stream()
                .map(seat -> {
                    SeatStatusVO vo = new SeatStatusVO();
                    vo.setSeatNumber(seat.getSeatNumber());
                    vo.setStatus(seat.getStatus());
                    vo.setId(seat.getId()); // 添加id字段
                    vo.setType(seat.getType()); // 添加type字段
                    return vo;
                })
                .collect(Collectors.toList());
    }

    // ========== 2. 创建座位（同步 Redis Hash 和 ES） ==========
    @Override
    @Transactional
    public Long createSeat(CreateSeatRequest request) {
        // 校验区域存在
        StudyArea area = studyAreaMapper.selectById(request.getAreaId());
        if (area == null) {
            throw new BusinessException("区域不存在");
        }

        // 创建座位
        Seat seat = new Seat();
        BeanUtils.copyProperties(request, seat);
        if (seat.getStatus() == null) {
            seat.setStatus(1); // 默认可用
        }

        int rows = seatMapper.insert(seat);
        if (rows <= 0) {
            return null;
        }

        // 更新区域座位数
        area.setTotalSeats(area.getTotalSeats() + 1);
        if (seat.getStatus() == 1) { // 座位状态为可用
            area.setAvailableSeats(area.getAvailableSeats() + 1);
        }
        studyAreaMapper.updateById(area);

        // 写 Redis Hash
        String hashKey = String.format(RedisKeyConstants.SEAT_STATUS_BY_AREA, seat.getAreaId());
        stringRedisTemplate.opsForHash().put(hashKey, seat.getSeatNumber(), String.valueOf(seat.getStatus()));

        return seat.getId();
    }

    // 异步同步座位到ES（在事务提交后执行）
    public void syncSeatToES(Long seatId) {
        try {
            // 查询座位信息
            Seat seat = seatMapper.selectById(seatId);
            if (seat != null) {
                searchServiceClient.indexSeat(seatId);
                searchServiceClient.indexArea(seat.getAreaId());
                log.info("座位创建成功，已同步到ES，座位ID: {}, 区域ID: {}", seatId, seat.getAreaId());
            }
        } catch (Exception e) {
            log.error("同步座位到ES失败: {}", e.getMessage(), e);
            // 同步失败不影响主流程
        }
    }

    // ========== 3. 删除座位（清理 Redis Hash 和 ES） ==========
    @Override
    @Transactional
    public boolean deleteSeat(Long id) {
        // 查原座位（获取 areaId + seatNumber + status）
        Seat seat = seatMapper.selectById(id);
        if (seat == null) {
            return true; // 幂等
        }

        Long areaId = seat.getAreaId();
        Integer seatStatus = seat.getStatus();
        String seatNumber = seat.getSeatNumber();

        // 物理删除
        int rows = seatMapper.deleteById(id);
        if (rows <= 0) {
            return false;
        }

        // 更新区域座位数
        StudyArea area = studyAreaMapper.selectById(areaId);
        if (area != null) {
            area.setTotalSeats(Math.max(0, area.getTotalSeats() - 1));
            if (seatStatus == 1) { // 座位状态为可用
                area.setAvailableSeats(Math.max(0, area.getAvailableSeats() - 1));
            }
            studyAreaMapper.updateById(area);
        }

        // 从 Redis Hash 删除
        String hashKey = String.format(RedisKeyConstants.SEAT_STATUS_BY_AREA, areaId);
        stringRedisTemplate.opsForHash().delete(hashKey, seatNumber);

        // 从 Elasticsearch 删除
        try {
            searchServiceClient.deleteSeatFromIndex(id);
            if (area != null) {
                searchServiceClient.indexArea(area.getId());
            }
            log.info("座位删除成功，已从ES同步删除，座位ID: {}", id);
        } catch (Exception e) {
            // 捕获404错误，视为成功（因为资源可能已经不存在于ES中）
            if (e.getMessage() != null && e.getMessage().contains("404")) {
                log.info("座位在ES中不存在，视为删除成功，座位ID: {}", id);
            } else {
                log.error("从ES删除座位失败: {}", e.getMessage(), e);
            }
            // 同步失败不影响主流程
        }

        return true;
    }

    // ========== 4. 更新座位状态（同步 Redis Hash 和 ES） ==========
    @Override
    @Transactional
    public boolean updateSeatStatus(Long seatId, Integer newStatus) {
        // 查询座位信息
        Seat seat = seatMapper.selectById(seatId);
        if (seat == null) {
            return false;
        }

        Integer oldStatus = seat.getStatus();

        // 更新座位状态
        Seat updateSeat = new Seat();
        updateSeat.setId(seatId);
        updateSeat.setStatus(newStatus);
        int rows = seatMapper.updateById(updateSeat);

        if (rows <= 0) {
            return false;
        }

        // 更新区域可用座位数
        StudyArea area = studyAreaMapper.selectById(seat.getAreaId());
        if (area != null) {
            // 处理旧状态
            if (oldStatus == 1) { // 旧状态为可用
                area.setAvailableSeats(Math.max(0, area.getAvailableSeats() - 1));
            }
            // 处理新状态
            if (newStatus == 1) { // 新状态为可用
                area.setAvailableSeats(area.getAvailableSeats() + 1);
            }
            studyAreaMapper.updateById(area);
        }

        // 更新 Redis
        String hashKey = String.format(RedisKeyConstants.SEAT_STATUS_BY_AREA, seat.getAreaId());
        stringRedisTemplate.opsForHash().put(hashKey, seat.getSeatNumber(), String.valueOf(newStatus));

        return true;
    }

    // 异步同步座位状态到ES（在事务提交后执行）
    public void syncSeatStatusToES(Long seatId, Long areaId) {
        try {
            searchServiceClient.indexSeat(seatId);
            if (areaId != null) {
                searchServiceClient.indexArea(areaId);
            }
            log.info("座位状态更新成功，已同步到ES，座位ID: {}", seatId);
        } catch (Exception e) {
            log.error("同步座位状态到ES失败: {}", e.getMessage(), e);
            // 同步失败不影响主流程
        }
    }

    // ========== 5. 更新座位信息（seatNumber 变更时同步 Redis 和 ES） ==========
    @Override
    public boolean updateSeat(Long id, UpdateSeatRequest request) {
        // 查原座位
        Seat existingSeat = seatMapper.selectById(id);
        if (existingSeat == null) {
            return false;
        }

        // 构建更新对象（仅 seatNumber/type）
        Seat seat = new Seat();
        seat.setId(id);
        if (request.getSeatNumber() != null) {
            seat.setSeatNumber(request.getSeatNumber());
        }
        if (request.getType() != null) {
            seat.setType(request.getType());
        }

        int rows = seatMapper.updateById(seat);
        if (rows <= 0) {
            return false;
        }

        // 若 seatNumber 变更，需同步更新 Redis Hash
        if (request.getSeatNumber() != null &&
                !request.getSeatNumber().equals(existingSeat.getSeatNumber())) {

            String hashKey = String.format(RedisKeyConstants.SEAT_STATUS_BY_AREA, existingSeat.getAreaId());
            // 1. 删除旧 key
            stringRedisTemplate.opsForHash().delete(hashKey, existingSeat.getSeatNumber());
            // 2. 写入新 key
            stringRedisTemplate.opsForHash().put(hashKey, request.getSeatNumber(),
                    String.valueOf(existingSeat.getStatus()));
        }

        // 同步到 Elasticsearch
        try {
            searchServiceClient.indexSeat(id);
            log.info("座位信息更新成功，已同步到ES，座位ID: {}", id);
        } catch (Exception e) {
            log.error("同步座位信息到ES失败: {}", e.getMessage(), e);
            // 同步失败不影响主流程
        }

        return true;
    }

    // ========== 以下方法不涉及 Redis，保持原样（仅修正 is_deleted） ==========
    @Override
    public Seat getSeatById(Long seatId) {
        try (HintManager hintManager = HintManager.getInstance()) {
            // 强制走主库
            hintManager.setWriteRouteOnly();
            return seatMapper.selectById(seatId);
        }
    }

    @Override
    public List<StudyArea> getStudyAreas(Integer status) {
        QueryWrapper<StudyArea> queryWrapper = new QueryWrapper<>();
        if (status != null) {
            queryWrapper.eq("status", status);
        }
        return studyAreaMapper.selectList(queryWrapper);
    }

    @Override
    @Transactional
    public boolean updateStudyArea(Long id, UpdateStudyAreaRequest request) {
        // 查询原区域信息
        StudyArea oldArea = studyAreaMapper.selectById(id);
        if (oldArea == null) {
            return false;
        }

        Integer oldStatus = oldArea.getStatus();

        // 更新区域信息
        StudyArea area = new StudyArea();
        area.setId(id);
        BeanUtils.copyProperties(request, area);
        int rows = studyAreaMapper.updateById(area);
        if (rows <= 0) {
            return false;
        }

        Integer newStatus = area.getStatus();

        // 处理区域状态变更
        if (!oldStatus.equals(newStatus)) {
            if (newStatus == 0) { // 区域状态变更为关闭
                // 将区域内所有可用座位状态改为关闭
                QueryWrapper<Seat> seatQueryWrapper = new QueryWrapper<>();
                seatQueryWrapper.eq("area_id", id);
                seatQueryWrapper.eq("status", 1); // 只处理可用状态的座位
                List<Seat> seats = seatMapper.selectList(seatQueryWrapper);
                if (!seats.isEmpty()) {
                    for (Seat seat : seats) {
                        seat.setStatus(4); // 关闭
                        seatMapper.updateById(seat);
                        // 更新 Redis
                        String hashKey = String.format(RedisKeyConstants.SEAT_STATUS_BY_AREA, id);
                        stringRedisTemplate.opsForHash().put(hashKey, seat.getSeatNumber(), "4");
                    }
                }
                // 可用座位数设为0
                area.setAvailableSeats(0);
                studyAreaMapper.updateById(area);
            } else if (newStatus == 1) { // 区域状态变更为开放
                // 将区域内所有关闭座位状态改为可用
                QueryWrapper<Seat> seatQueryWrapper = new QueryWrapper<>();
                seatQueryWrapper.eq("area_id", id);
                seatQueryWrapper.eq("status", 4); // 只处理关闭状态的座位
                List<Seat> seats = seatMapper.selectList(seatQueryWrapper);
                if (!seats.isEmpty()) {
                    for (Seat seat : seats) {
                        seat.setStatus(1); // 可用
                        seatMapper.updateById(seat);
                        // 更新 Redis
                        String hashKey = String.format(RedisKeyConstants.SEAT_STATUS_BY_AREA, id);
                        stringRedisTemplate.opsForHash().put(hashKey, seat.getSeatNumber(), "1");
                    }
                }
                // 重新计算可用座位数
                QueryWrapper<Seat> availableSeatQueryWrapper = new QueryWrapper<>();
                availableSeatQueryWrapper.eq("area_id", id);
                availableSeatQueryWrapper.eq("status", 1); // 只统计可用状态的座位
                long availableSeatCount = seatMapper.selectCount(availableSeatQueryWrapper);
                area.setAvailableSeats((int) availableSeatCount);
                studyAreaMapper.updateById(area);
            }
        }

        return true;
    }

    // 异步同步区域到ES（在事务提交后执行）
    public void syncAreaToES(Long areaId) {
        try {
            searchServiceClient.indexArea(areaId);
            // 同步区域内所有座位
            QueryWrapper<Seat> seatQueryWrapper = new QueryWrapper<>();
            seatQueryWrapper.eq("area_id", areaId);
            List<Seat> seats = seatMapper.selectList(seatQueryWrapper);
            if (!seats.isEmpty()) {
                for (Seat seat : seats) {
                    searchServiceClient.indexSeat(seat.getId());
                }
            }
            log.info("区域更新成功，已同步到ES，区域ID: {}", areaId);
        } catch (Exception e) {
            log.error("同步区域到ES失败: {}", e.getMessage(), e);
            // 同步失败不影响主流程
        }
    }

    @Override
    @Transactional
    public Long createStudyArea(CreateStudyAreaRequest request) {
        StudyArea area = new StudyArea();
        BeanUtils.copyProperties(request, area);
        // 总座位数和可用座位数默认为0
        if (area.getTotalSeats() == null) {
            area.setTotalSeats(0);
        }
        area.setAvailableSeats(0);
        int rows = studyAreaMapper.insert(area);
        if (rows <= 0) {
            return null;
        }
        return area.getId();
    }

    @Override
    @Transactional
    public boolean deleteStudyArea(Long id) {
        // 删除区域下的所有座位
        QueryWrapper<Seat> seatQueryWrapper = new QueryWrapper<>();
        seatQueryWrapper.eq("area_id", id);
        List<Seat> seats = seatMapper.selectList(seatQueryWrapper);
        if (!seats.isEmpty()) {
            for (Seat seat : seats) {
                seatMapper.deleteById(seat.getId());
                // 从 Redis Hash 删除
                String hashKey = String.format(RedisKeyConstants.SEAT_STATUS_BY_AREA, id);
                stringRedisTemplate.opsForHash().delete(hashKey, seat.getSeatNumber());
            }
        }

        // 删除区域
        int rows = studyAreaMapper.deleteById(id);
        if (rows <= 0) {
            return false;
        }

        // 同步到 Elasticsearch：删除区域和该区域的所有座位
        try {
            // 删除区域
            searchServiceClient.deleteAreaFromIndex(id);
            // 删除该区域的所有座位
            searchServiceClient.deleteSeatsByAreaFromIndex(id);
            log.info("区域删除成功，已从ES同步删除，区域ID: {}", id);
        } catch (Exception e) {
            // 捕获404错误，视为成功（因为资源可能已经不存在于ES中）
            if (e.getMessage() != null && e.getMessage().contains("404")) {
                log.info("区域在ES中不存在，视为删除成功，区域ID: {}", id);
            } else {
                log.error("从ES删除区域失败: {}", e.getMessage(), e);
            }
            // 同步失败不影响主流程
        }

        return true;
    }

    @Override
    public boolean updateAreaAvailableSeats(Long areaId, Integer change) {
        // 获取区域
        StudyArea area = studyAreaMapper.selectById(areaId);
        if (area == null) {
            return false;
        }

        // 更新可用座位数，确保不小于0
        int newAvailableSeats = area.getAvailableSeats() + change;
        if (newAvailableSeats < 0) {
            newAvailableSeats = 0;
        }

        // 更新区域
        area.setAvailableSeats(newAvailableSeats);
        int rows = studyAreaMapper.updateById(area);
        return rows > 0;
    }

    @Override
    public StudyArea getStudyAreaById(Long id) {
        try (HintManager hintManager = HintManager.getInstance()) {
            // 强制走主库
            hintManager.setWriteRouteOnly();
            return studyAreaMapper.selectById(id);
        }
    }

    @Override
    public List<Seat> getSeatList(Long areaId, Integer status, Integer page, Integer size) {
        QueryWrapper<Seat> queryWrapper = new QueryWrapper<>();
        if (areaId != null) {
            queryWrapper.eq("area_id", areaId);
        }
        if (status != null) {
            queryWrapper.eq("status", status);
        }

        IPage<Seat> pageParam = new Page<>(page != null ? page : 1, size != null ? size : 10);
        IPage<Seat> resultPage = seatMapper.selectPage(pageParam, queryWrapper);
        return resultPage.getRecords();
    }

    @Override
    public com.seig.common.domain.vo.SeatStatisticsVO getSeatStatistics() {
        com.seig.common.domain.vo.SeatStatisticsVO statisticsVO = new com.seig.common.domain.vo.SeatStatisticsVO();

        // 总座位数
        long totalSeats = seatMapper.selectCount(null);
        statisticsVO.setTotalSeats((int) totalSeats);

        // 可用座位数（状态为1）
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Seat> availableQuery = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        availableQuery.eq("status", 1);
        long availableSeats = seatMapper.selectCount(availableQuery);
        statisticsVO.setAvailableSeats((int) availableSeats);

        // 占用座位数（状态为2或3）
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Seat> occupiedQuery = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        occupiedQuery.in("status", 2, 3);
        long occupiedSeats = seatMapper.selectCount(occupiedQuery);
        statisticsVO.setOccupiedSeats((int) occupiedSeats);

        // 维护座位数（状态为4或5）
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Seat> maintenanceQuery = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        maintenanceQuery.in("status", 4, 5);
        long maintenanceSeats = seatMapper.selectCount(maintenanceQuery);
        statisticsVO.setMaintenanceSeats((int) maintenanceSeats);

        // 利用率
        double utilizationRate = totalSeats > 0 ? (double) occupiedSeats / totalSeats * 100 : 0;
        statisticsVO.setUtilizationRate(utilizationRate);

        return statisticsVO;
    }
}