package com.seig.searchservice.repository;

import com.seig.searchservice.document.SeatDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

/**
 * 座位搜索仓库 - 用于Elasticsearch操作
 */
@Repository
public interface SeatSearchRepository extends ElasticsearchRepository<SeatDocument, Long> {

    /**
     * 根据座位编号搜索
     */
    Page<SeatDocument> findBySeatNumberContaining(String seatNumber, Pageable pageable);

    /**
     * 根据座位类型搜索
     */
    Page<SeatDocument> findByType(Integer type, Pageable pageable);

    /**
     * 根据座位状态搜索
     */
    Page<SeatDocument> findByStatus(Integer status, Pageable pageable);

    /**
     * 根据区域ID搜索
     */
    Page<SeatDocument> findByAreaId(Long areaId, Pageable pageable);

    /**
     * 根据座位编号或区域名称搜索
     */
    Page<SeatDocument> findBySeatNumberContainingOrAreaNameContaining(String seatNumber, String areaName, Pageable pageable);

    /**
     * 根据区域ID和座位类型搜索
     */
    Page<SeatDocument> findByAreaIdAndType(Long areaId, Integer type, Pageable pageable);

    /**
     * 根据区域ID和座位状态搜索
     */
    Page<SeatDocument> findByAreaIdAndStatus(Long areaId, Integer status, Pageable pageable);

}
