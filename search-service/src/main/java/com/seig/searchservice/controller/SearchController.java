package com.seig.searchservice.controller;

import com.seig.common.util.Result;
import com.seig.searchservice.dto.SearchResultDTO;
import com.seig.searchservice.service.SearchService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 搜索控制器
 */
@Slf4j
@RestController
@RequestMapping("/")
public class SearchController {

    @Autowired
    private SearchService searchService;

    /**
     * 搜索座位、区域和公告
     * 
     * @param keyword 搜索关键词
     * @return 搜索结果
     */
    @GetMapping("search")
    public Result<List<SearchResultDTO>> search(@RequestParam String keyword) {
        log.info("搜索关键词: {}", keyword);
        try {
            List<SearchResultDTO> results = searchService.search(keyword);
            return Result.success(results);
        } catch (Exception e) {
            log.error("搜索失败: {}", e.getMessage(), e);
            return Result.error("搜索失败");
        }
    }

    /**
     * 搜索咨询投诉
     * 
     * @param keyword      搜索关键词
     * @param status       状态
     * @param feedbackType 反馈类型
     * @param userId       用户ID
     * @return 搜索结果
     */
    @GetMapping("search/feedback")
    public Result<List<SearchResultDTO>> searchFeedback(
            @RequestParam String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String feedbackType,
            @RequestHeader("X-User-Id") Long userId) {
        log.info("搜索咨询投诉，关键词: {}, 状态: {}, 类型: {}, 用户ID: {}", keyword, status, feedbackType, userId);
        try {
            List<SearchResultDTO> results = searchService.searchFeedback(keyword, status, feedbackType, userId);
            return Result.success(results);
        } catch (Exception e) {
            log.error("搜索咨询投诉失败: {}", e.getMessage(), e);
            return Result.error("搜索咨询投诉失败");
        }
    }

    /**
     * 索引所有数据到Elasticsearch
     */
    @PostMapping("search/index-all")
    public Result<Void> indexAllData() {
        log.info("开始索引所有数据到Elasticsearch");
        try {
            searchService.indexAllAreas();
            searchService.indexAllSeats();
            searchService.indexAllAnnouncements();

            log.info("索引所有数据完成");
            return Result.success();
        } catch (Exception e) {
            log.error("索引所有数据失败: {}", e.getMessage(), e);
            return Result.error("索引所有数据失败");
        }
    }

    /**
     * 索引单个区域到Elasticsearch
     */
    @PostMapping("search/index/area/{id}")
    public Result<Void> indexArea(@PathVariable("id") Long id) {
        log.info("索引区域到ES，区域ID: {}", id);
        try {
            searchService.indexArea(id);
            return Result.success();
        } catch (Exception e) {
            log.error("索引区域失败: {}", e.getMessage(), e);
            return Result.error("索引区域失败");
        }
    }

    /**
     * 索引单个座位到Elasticsearch
     */
    @PostMapping("search/index/seat/{id}")
    public Result<Void> indexSeat(@PathVariable("id") Long id) {
        log.info("索引座位到ES，座位ID: {}", id);
        try {
            searchService.indexSeat(id);
            return Result.success();
        } catch (Exception e) {
            log.error("索引座位失败: {}", e.getMessage(), e);
            return Result.error("索引座位失败");
        }
    }

    /**
     * 索引单个公告到Elasticsearch
     */
    @PostMapping("search/index/announcement/{id}")
    public Result<Void> indexAnnouncement(@PathVariable("id") Long id) {
        log.info("索引公告到ES，公告ID: {}", id);
        try {
            searchService.indexAnnouncement(id);
            return Result.success();
        } catch (Exception e) {
            log.error("索引公告失败: {}", e.getMessage(), e);
            return Result.error("索引公告失败");
        }
    }

    /**
     * 从Elasticsearch删除区域
     */
    @DeleteMapping("search/index/area/{id}")
    public Result<Void> deleteAreaFromIndex(@PathVariable("id") Long id) {
        log.info("从ES删除区域，区域ID: {}", id);
        try {
            searchService.deleteAreaFromIndex(id);
            return Result.success();
        } catch (Exception e) {
            log.error("从ES删除区域失败: {}", e.getMessage(), e);
            return Result.error("从ES删除区域失败");
        }
    }

    /**
     * 从Elasticsearch删除座位
     */
    @DeleteMapping("search/index/seat/{id}")
    public Result<Void> deleteSeatFromIndex(@PathVariable("id") Long id) {
        log.info("从ES删除座位，座位ID: {}", id);
        try {
            searchService.deleteSeatFromIndex(id);
            return Result.success();
        } catch (Exception e) {
            log.error("从ES删除座位失败: {}", e.getMessage(), e);
            return Result.error("从ES删除座位失败");
        }
    }

    /**
     * 从Elasticsearch删除公告
     */
    @DeleteMapping("search/index/announcement/{id}")
    public Result<Void> deleteAnnouncementFromIndex(@PathVariable("id") Long id) {
        log.info("从ES删除公告，公告ID: {}", id);
        try {
            searchService.deleteAnnouncementFromIndex(id);
            return Result.success();
        } catch (Exception e) {
            log.error("从ES删除公告失败: {}", e.getMessage(), e);
            return Result.error("从ES删除公告失败");
        }
    }

    /**
     * 从Elasticsearch删除指定区域的所有座位
     */
    @DeleteMapping("search/index/seats/area/{id}")
    public Result<Void> deleteSeatsByAreaFromIndex(@PathVariable("id") Long id) {
        log.info("从ES删除区域的所有座位，区域ID: {}", id);
        try {
            searchService.deleteSeatsByAreaFromIndex(id);
            return Result.success();
        } catch (Exception e) {
            log.error("从ES删除区域的座位失败: {}", e.getMessage(), e);
            return Result.error("从ES删除区域的座位失败");
        }
    }
}
