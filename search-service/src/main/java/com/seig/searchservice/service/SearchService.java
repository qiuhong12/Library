package com.seig.searchservice.service;

import com.seig.searchservice.dto.SearchResultDTO;
import java.util.List;

/**
 * 搜索服务接口
 */
public interface SearchService {

    /**
     * 搜索座位、区域和公告
     * 
     * @param keyword 搜索关键词
     * @return 搜索结果列表
     */
    List<SearchResultDTO> search(String keyword);

    /**
     * 搜索咨询投诉
     * 
     * @param keyword      搜索关键词
     * @param status       状态
     * @param feedbackType 反馈类型
     * @param userId       用户ID
     * @return 搜索结果列表
     */
    List<SearchResultDTO> searchFeedback(String keyword, Integer status, String feedbackType, Long userId);

    /**
     * 索引所有区域数据到Elasticsearch
     */
    void indexAllAreas();

    /**
     * 索引所有座位数据到Elasticsearch
     */
    void indexAllSeats();

    /**
     * 索引所有公告数据到Elasticsearch
     */
    void indexAllAnnouncements();

    /**
     * 索引单个区域到Elasticsearch
     * 
     * @param areaId 区域ID
     */
    void indexArea(Long areaId);

    /**
     * 索引单个座位到Elasticsearch
     * 
     * @param seatId 座位ID
     */
    void indexSeat(Long seatId);

    /**
     * 索引单个公告到Elasticsearch
     * 
     * @param announcementId 公告ID
     */
    void indexAnnouncement(Long announcementId);

    /**
     * 从Elasticsearch删除区域
     * 
     * @param areaId 区域ID
     */
    void deleteAreaFromIndex(Long areaId);

    /**
     * 从Elasticsearch删除座位
     * 
     * @param seatId 座位ID
     */
    void deleteSeatFromIndex(Long seatId);

    /**
     * 从Elasticsearch删除公告
     * 
     * @param announcementId 公告ID
     */
    void deleteAnnouncementFromIndex(Long announcementId);

    /**
     * 从Elasticsearch删除指定区域的所有座位
     * 
     * @param areaId 区域ID
     */
    void deleteSeatsByAreaFromIndex(Long areaId);

}
