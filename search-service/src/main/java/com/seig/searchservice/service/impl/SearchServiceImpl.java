package com.seig.searchservice.service.impl;

import com.seig.common.util.Result;
import com.seig.common.domain.po.Seat;
import com.seig.common.domain.po.StudyArea;
import com.seig.common.domain.po.UserFeedback;
import com.seig.searchservice.document.SeatDocument;
import com.seig.searchservice.document.StudyAreaDocument;
import com.seig.searchservice.document.AnnouncementDocument;
import com.seig.searchservice.dto.SearchResultDTO;
import com.seig.searchservice.repository.SeatSearchRepository;
import com.seig.searchservice.repository.StudyAreaSearchRepository;
import com.seig.searchservice.repository.AnnouncementSearchRepository;
import com.seig.searchservice.service.SearchService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 搜索服务实现
 */
@Slf4j
@Service
public class SearchServiceImpl implements SearchService {

    // 日期时间格式化器，用于Elasticsearch的date_time_no_millis格式
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @Autowired
    private StudyAreaSearchRepository studyAreaSearchRepository;

    @Autowired
    private SeatSearchRepository seatSearchRepository;

    @Autowired
    private AnnouncementSearchRepository announcementSearchRepository;

    @Autowired
    private SeatServiceClient seatServiceClient;

    @Autowired
    private NotificationServiceClient notificationServiceClient;

    @Autowired
    private FeedbackServiceClient feedbackServiceClient;

    @Autowired
    private ElasticsearchOperations elasticsearchOperations;

    /**
     * 搜索座位、区域和公告
     */
    @Override
    public List<SearchResultDTO> search(String keyword) {
        log.info("搜索关键词: {}", keyword);
        List<SearchResultDTO> results = new ArrayList<>();

        try {
            // 1. 搜索区域
            Pageable pageable = PageRequest.of(0, 10);
            Page<StudyAreaDocument> areaResults = studyAreaSearchRepository
                    .findByAreaNameContainingOrLocationContaining(keyword, keyword, pageable);

            // 转换区域结果
            results.addAll(areaResults.getContent().stream().map(area -> {
                SearchResultDTO dto = new SearchResultDTO();
                dto.setId(area.getId());
                dto.setType("区域");
                dto.setName(area.getAreaName());
                dto.setDetail("位置: " + area.getLocation() + ", 总座位数: " + area.getTotalSeats() + ", 可用座位数: "
                        + area.getAvailableSeats() + ", 状态: " + area.getStatusText());
                dto.setAreaId(area.getId());
                dto.setAreaName(area.getAreaName());
                return dto;
            }).collect(Collectors.toList()));

            // 2. 搜索座位
            Page<SeatDocument> seatResults = seatSearchRepository
                    .findBySeatNumberContainingOrAreaNameContaining(keyword, keyword, pageable);

            // 转换座位结果
            results.addAll(seatResults.getContent().stream().map(seat -> {
                SearchResultDTO dto = new SearchResultDTO();
                dto.setId(seat.getId());
                dto.setType("座位");
                dto.setName(seat.getSeatNumber());
                dto.setDetail(
                        "区域: " + seat.getAreaName() + ", 类型: " + seat.getTypeText() + ", 状态: " + seat.getStatusText());
                dto.setAreaId(seat.getAreaId());
                dto.setSeatId(seat.getId());
                dto.setSeatNumber(seat.getSeatNumber());
                dto.setSeatType(seat.getTypeText());
                dto.setSeatStatus(seat.getStatusText());
                dto.setAreaName(seat.getAreaName());
                return dto;
            }).collect(Collectors.toList()));

            // 3. 搜索公告
            Page<AnnouncementDocument> announcementResults = announcementSearchRepository
                    .findByTitleContainingOrContentContaining(keyword, keyword, pageable);

            // 转换公告结果
            results.addAll(announcementResults.getContent().stream().map(announcement -> {
                SearchResultDTO dto = new SearchResultDTO();
                dto.setId(announcement.getId());
                dto.setType("公告");
                dto.setName(announcement.getTitle());
                dto.setDetail("有效范围: " + announcement.getEffectiveScopeText() + ", 发布时间: "
                        + announcement.getPublishTime() + ", 状态: " + announcement.getPublishedStatusText());
                return dto;
            }).collect(Collectors.toList()));

        } catch (Exception e) {
            log.error("搜索失败: {}", e.getMessage(), e);
            // 搜索失败时，从数据库直接查询
            results.addAll(searchFromDatabase(keyword));
        }

        log.info("搜索完成，结果数量: {}", results.size());
        return results;
    }

    /**
     * 搜索咨询投诉
     */
    @Override
    public List<SearchResultDTO> searchFeedback(String keyword, Integer status, String feedbackType, Long userId) {
        log.info("搜索咨询投诉，关键词: {}, 状态: {}, 类型: {}, 用户ID: {}", keyword, status, feedbackType, userId);
        List<SearchResultDTO> results = new ArrayList<>();

        try {
            // 使用feedback-service的搜索接口
            Result<?> result = feedbackServiceClient.searchFeedback(keyword, 1, 100);
            if (result != null && result.getCode() == 200 && result.getData() != null) {
                // 处理返回的数据
                Object data = result.getData();
                if (data instanceof java.util.Map) {
                    java.util.Map<?, ?> dataMap = (java.util.Map<?, ?>) data;
                    Object recordsObj = dataMap.get("records");
                    if (recordsObj instanceof java.util.List) {
                        java.util.List<?> records = (java.util.List<?>) recordsObj;
                        for (Object record : records) {
                            if (record instanceof java.util.Map) {
                                java.util.Map<?, ?> recordMap = (java.util.Map<?, ?>) record;
                                // 提取字段
                                Long id = recordMap.get("id") != null ? Long.parseLong(recordMap.get("id").toString())
                                        : null;
                                Long recordUserId = recordMap.get("userId") != null
                                        ? Long.parseLong(recordMap.get("userId").toString())
                                        : null;
                                String feedbackTypeStr = recordMap.get("feedbackType") != null
                                        ? recordMap.get("feedbackType").toString()
                                        : null;
                                String content = recordMap.get("content") != null ? recordMap.get("content").toString()
                                        : null;
                                Integer statusInt = recordMap.get("status") != null
                                        ? Integer.parseInt(recordMap.get("status").toString())
                                        : null;
                                Object createTimeObj = recordMap.get("createTime");
                                String createTime = null;
                                if (createTimeObj != null) {
                                    createTime = createTimeObj.toString();
                                    // 移除末尾的逗号
                                    if (createTime.endsWith(",")) {
                                        createTime = createTime.substring(0, createTime.length() - 1);
                                    }
                                }
                                String statusText = getStatusText(statusInt);
                                // 移除末尾的逗号
                                if (statusText.endsWith(",")) {
                                    statusText = statusText.substring(0, statusText.length() - 1);
                                }
                                String replyContent = recordMap.get("replyContent") != null
                                        ? recordMap.get("replyContent").toString()
                                        : null;

                                // 只返回当前用户的反馈记录
                                if (id != null && recordUserId != null && recordUserId.equals(userId)) {
                                    SearchResultDTO dto = new SearchResultDTO();
                                    dto.setId(id);
                                    dto.setType("咨询投诉");
                                    dto.setName(feedbackTypeStr != null && "consultation".equals(feedbackTypeStr) ? "咨询"
                                            : "投诉");
                                    dto.setDetail("状态: " + statusText + " 提交时间: " + createTime + " 内容: "
                                            + content + " 回复内容: " + (replyContent != null ? replyContent : "暂无回复"));
                                    results.add(dto);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("搜索咨询投诉失败: {}", e.getMessage(), e);
        }

        log.info("搜索咨询投诉完成，结果数量: {}", results.size());
        return results;
    }

    /**
     * 获取状态文本
     */
    private String getStatusText(Integer status) {
        if (status == null)
            return "未回复";
        switch (status) {
            case 1:
                return "待处理";
            case 2:
                return "处理中";
            case 3:
                return "已回复";
            case 4:
                return "已关闭";
            default:
                return "未回复";
        }
    }

    /**
     * 从数据库直接查询（搜索失败时的兜底方案）
     */
    private List<SearchResultDTO> searchFromDatabase(String keyword) {
        List<SearchResultDTO> results = new ArrayList<>();
        try {
            // 查询所有区域
            Result<List<StudyArea>> areaResult = seatServiceClient.getStudyAreas(null);
            if (areaResult != null && areaResult.getData() != null) {
                results.addAll(areaResult.getData().stream()
                        .filter(area -> area.getAreaName().contains(keyword) || area.getLocation().contains(keyword))
                        .map(area -> {
                            SearchResultDTO dto = new SearchResultDTO();
                            dto.setId(area.getId());
                            dto.setType("区域");
                            dto.setName(area.getAreaName());
                            dto.setDetail("位置: " + area.getLocation() + ", 总座位数: " + area.getTotalSeats() + ", 可用座位数: "
                                    + area.getAvailableSeats() + ", 状态: "
                                    + StudyAreaDocument.getStatusText(area.getStatus()));
                            dto.setAreaId(area.getId());
                            dto.setAreaName(area.getAreaName());
                            return dto;
                        })
                        .collect(Collectors.toList()));
            }

            // 查询所有座位
            Result<List<Seat>> seatResult = seatServiceClient.getSeats(null, null, 1, 100);
            if (seatResult != null && seatResult.getData() != null) {
                results.addAll(seatResult.getData().stream()
                        .filter(seat -> seat.getSeatNumber().contains(keyword))
                        .map(seat -> {
                            SearchResultDTO dto = new SearchResultDTO();
                            dto.setId(seat.getId());
                            dto.setType("座位");
                            dto.setName(seat.getSeatNumber());
                            dto.setDetail(
                                    "区域ID: " + seat.getAreaId() + ", 类型: " + SeatDocument.getTypeText(seat.getType())
                                            + ", 状态: " + SeatDocument.getStatusText(seat.getStatus()));
                            dto.setAreaId(seat.getAreaId());
                            dto.setSeatId(seat.getId());
                            dto.setSeatNumber(seat.getSeatNumber());
                            dto.setSeatType(SeatDocument.getTypeText(seat.getType()));
                            dto.setSeatStatus(SeatDocument.getStatusText(seat.getStatus()));
                            // 查询区域名称
                            Result<StudyArea> areaInfo = seatServiceClient.getStudyAreaById(seat.getAreaId());
                            if (areaInfo != null && areaInfo.getData() != null) {
                                dto.setAreaName(areaInfo.getData().getAreaName());
                                dto.setDetail("区域: " + areaInfo.getData().getAreaName() + ", 类型: "
                                        + SeatDocument.getTypeText(seat.getType()) + ", 状态: "
                                        + SeatDocument.getStatusText(seat.getStatus()));
                            }
                            return dto;
                        })
                        .collect(Collectors.toList()));
            }

            // 查询所有公告
            Result<List<com.seig.common.domain.po.Announcement>> announcementResult = notificationServiceClient
                    .getAnnouncements();
            if (announcementResult != null && announcementResult.getData() != null) {
                results.addAll(announcementResult.getData().stream()
                        .filter(announcement -> announcement.getTitle().contains(keyword)
                                || announcement.getContent().contains(keyword))
                        .map(announcement -> {
                            SearchResultDTO dto = new SearchResultDTO();
                            dto.setId(announcement.getId());
                            dto.setType("公告");
                            dto.setName(announcement.getTitle());
                            String scopeText = "ALL".equals(announcement.getEffectiveScope()) ? "全体" : "区域";
                            dto.setDetail("有效范围: " + scopeText + ", 发布时间: " + announcement.getPublishTime() + ", 状态: "
                                    + (announcement.getIsPublished() == 1 ? "已发布" : "未发布"));
                            return dto;
                        })
                        .collect(Collectors.toList()));
            }
        } catch (Exception e) {
            log.error("数据库查询失败: {}", e.getMessage(), e);
        }
        return results;
    }

    /**
     * 索引所有区域数据到Elasticsearch
     */
    @Override
    public void indexAllAreas() {
        try {
            Result<List<StudyArea>> result = seatServiceClient.getStudyAreas(null);
            if (result != null && result.getData() != null) {
                List<StudyAreaDocument> documents = result.getData().stream()
                        .map(area -> {
                            StudyAreaDocument doc = new StudyAreaDocument();
                            doc.setId(area.getId());
                            doc.setAreaName(area.getAreaName());
                            doc.setLocation(area.getLocation());
                            doc.setOpenTime(area.getOpenTime() != null ? area.getOpenTime().toString() : null);
                            doc.setCloseTime(area.getCloseTime() != null ? area.getCloseTime().toString() : null);
                            doc.setTotalSeats(area.getTotalSeats());
                            doc.setAvailableSeats(area.getAvailableSeats());
                            doc.setStatus(area.getStatus());
                            doc.setStatusText(StudyAreaDocument.getStatusText(area.getStatus()));
                            doc.setCreateTime(
                                    area.getCreateTime() != null ? DATE_TIME_FORMATTER.format(area.getCreateTime())
                                            : null);
                            doc.setUpdateTime(
                                    area.getUpdateTime() != null ? DATE_TIME_FORMATTER.format(area.getUpdateTime())
                                            : null);
                            return doc;
                        })
                        .collect(Collectors.toList());
                studyAreaSearchRepository.saveAll(documents);
                log.info("索引区域数据完成，数量: {}", documents.size());
            }
        } catch (Exception e) {
            log.error("索引区域数据失败: {}", e.getMessage(), e);
            // 索引失败不影响主流程
        }
    }

    /**
     * 索引所有座位数据到Elasticsearch
     */
    @Override
    public void indexAllSeats() {
        try {
            Result<List<Seat>> result = seatServiceClient.getSeats(null, null, 1, 1000);
            if (result != null && result.getData() != null) {
                List<SeatDocument> documents = new ArrayList<>();
                for (Seat seat : result.getData()) {
                    SeatDocument doc = new SeatDocument();
                    doc.setId(seat.getId());
                    doc.setSeatNumber(seat.getSeatNumber());
                    doc.setAreaId(seat.getAreaId());
                    doc.setType(seat.getType());
                    doc.setStatus(seat.getStatus());
                    doc.setTypeText(SeatDocument.getTypeText(seat.getType()));
                    doc.setStatusText(SeatDocument.getStatusText(seat.getStatus()));
                    doc.setCreateTime(
                            seat.getCreateTime() != null ? DATE_TIME_FORMATTER.format(seat.getCreateTime()) : null);
                    doc.setUpdateTime(
                            seat.getUpdateTime() != null ? DATE_TIME_FORMATTER.format(seat.getUpdateTime()) : null);
                    // 查询区域名称
                    Result<StudyArea> areaResult = seatServiceClient.getStudyAreaById(seat.getAreaId());
                    if (areaResult != null && areaResult.getData() != null) {
                        doc.setAreaName(areaResult.getData().getAreaName());
                    }
                    documents.add(doc);
                }
                seatSearchRepository.saveAll(documents);
                log.info("索引座位数据完成，数量: {}", documents.size());
            }
        } catch (Exception e) {
            log.error("索引座位数据失败: {}", e.getMessage(), e);
            // 索引失败不影响主流程
        }
    }

    /**
     * 索引所有公告数据到Elasticsearch
     */
    @Override
    public void indexAllAnnouncements() {
        try {
            Result<List<com.seig.common.domain.po.Announcement>> result = notificationServiceClient.getAnnouncements();
            if (result != null && result.getData() != null) {
                List<AnnouncementDocument> documents = result.getData().stream()
                        .map(announcement -> {
                            AnnouncementDocument doc = new AnnouncementDocument();
                            doc.setId(announcement.getId());
                            doc.setTitle(announcement.getTitle());
                            doc.setContent(announcement.getContent());
                            doc.setPublishTime(announcement.getPublishTime() != null
                                    ? DATE_TIME_FORMATTER.format(announcement.getPublishTime())
                                    : null);
                            doc.setEffectiveScope(announcement.getEffectiveScope());
                            doc.setTargetAreaIds(announcement.getTargetAreaIds());
                            doc.setIsPublished(announcement.getIsPublished());
                            doc.setPublisherId(announcement.getPublisherId());
                            doc.setCreateTime(announcement.getCreateTime() != null
                                    ? DATE_TIME_FORMATTER.format(announcement.getCreateTime())
                                    : null);
                            doc.setUpdateTime(announcement.getUpdateTime() != null
                                    ? DATE_TIME_FORMATTER.format(announcement.getUpdateTime())
                                    : null);
                            return doc;
                        })
                        .collect(Collectors.toList());
                announcementSearchRepository.saveAll(documents);
                log.info("索引公告数据完成，数量: {}", documents.size());
            }
        } catch (Exception e) {
            log.error("索引公告数据失败: {}", e.getMessage(), e);
            // 索引失败不影响主流程
        }
    }

    /**
     * 索引单个区域到Elasticsearch
     */
    @Override
    public void indexArea(Long areaId) {
        try {
            Result<StudyArea> result = seatServiceClient.getStudyAreaById(areaId);
            if (result != null && result.getData() != null) {
                StudyArea area = result.getData();
                StudyAreaDocument doc = new StudyAreaDocument();
                doc.setId(area.getId());
                doc.setAreaName(area.getAreaName());
                doc.setLocation(area.getLocation());
                doc.setOpenTime(area.getOpenTime() != null ? area.getOpenTime().toString() : null);
                doc.setCloseTime(area.getCloseTime() != null ? area.getCloseTime().toString() : null);
                doc.setTotalSeats(area.getTotalSeats());
                doc.setAvailableSeats(area.getAvailableSeats());
                doc.setStatus(area.getStatus());
                doc.setStatusText(StudyAreaDocument.getStatusText(area.getStatus()));
                doc.setCreateTime(
                        area.getCreateTime() != null ? DATE_TIME_FORMATTER.format(area.getCreateTime()) : null);
                doc.setUpdateTime(
                        area.getUpdateTime() != null ? DATE_TIME_FORMATTER.format(area.getUpdateTime()) : null);
                studyAreaSearchRepository.save(doc);
                log.info("索引区域完成: {}", areaId);
            }
        } catch (Exception e) {
            log.error("索引区域失败: {}", e.getMessage(), e);
            // 索引失败不影响主流程
        }
    }

    /**
     * 索引单个座位到Elasticsearch
     */
    @Override
    public void indexSeat(Long seatId) {
        try {
            log.info("开始索引座位: {}", seatId);
            Result<Seat> result = seatServiceClient.getSeatById(seatId);
            log.info("获取座位信息结果: code={}, message={}, data={}",
                    result != null ? result.getCode() : "null",
                    result != null ? result.getMessage() : "null",
                    result != null && result.getData() != null ? "seat对象" : "null");

            if (result != null && result.getData() != null) {
                Seat seat = result.getData();
                log.info("座位信息: id={}, number={}, areaId={}, type={}, status={}",
                        seat.getId(), seat.getSeatNumber(), seat.getAreaId(), seat.getType(), seat.getStatus());

                SeatDocument doc = new SeatDocument();
                doc.setId(seat.getId());
                doc.setSeatNumber(seat.getSeatNumber());
                doc.setAreaId(seat.getAreaId());
                doc.setType(seat.getType());
                doc.setStatus(seat.getStatus());
                doc.setTypeText(SeatDocument.getTypeText(seat.getType()));
                doc.setStatusText(SeatDocument.getStatusText(seat.getStatus()));
                doc.setCreateTime(
                        seat.getCreateTime() != null ? DATE_TIME_FORMATTER.format(seat.getCreateTime()) : null);
                doc.setUpdateTime(
                        seat.getUpdateTime() != null ? DATE_TIME_FORMATTER.format(seat.getUpdateTime()) : null);

                // 查询区域名称
                log.info("查询区域信息，areaId: {}", seat.getAreaId());
                Result<StudyArea> areaResult = seatServiceClient.getStudyAreaById(seat.getAreaId());
                log.info("获取区域信息结果: code={}, message={}, data={}",
                        areaResult != null ? areaResult.getCode() : "null",
                        areaResult != null ? areaResult.getMessage() : "null",
                        areaResult != null && areaResult.getData() != null ? "area对象" : "null");

                if (areaResult != null && areaResult.getData() != null) {
                    doc.setAreaName(areaResult.getData().getAreaName());
                    log.info("区域名称: {}", areaResult.getData().getAreaName());
                }

                log.info("准备保存座位文档到ES: {}", doc);
                elasticsearchOperations.save(doc);
                elasticsearchOperations.indexOps(SeatDocument.class).refresh();
                log.info("索引座位完成: {}", seatId);
            }
        } catch (Exception e) {
            log.error("索引座位失败: {}", e.getMessage(), e);
            // 索引失败不影响主流程
        }
    }

    /**
     * 索引单个公告到Elasticsearch
     */
    @Override
    public void indexAnnouncement(Long announcementId) {
        try {
            Result<com.seig.common.domain.po.Announcement> result = notificationServiceClient
                    .getAnnouncementById(announcementId);
            if (result != null && result.getData() != null) {
                com.seig.common.domain.po.Announcement announcement = result.getData();
                AnnouncementDocument doc = new AnnouncementDocument();
                doc.setId(announcement.getId());
                doc.setTitle(announcement.getTitle());
                doc.setContent(announcement.getContent());
                doc.setPublishTime(announcement.getPublishTime() != null
                        ? DATE_TIME_FORMATTER.format(announcement.getPublishTime())
                        : null);
                doc.setEffectiveScope(announcement.getEffectiveScope());
                doc.setTargetAreaIds(announcement.getTargetAreaIds());
                doc.setIsPublished(announcement.getIsPublished());
                doc.setPublisherId(announcement.getPublisherId());
                doc.setCreateTime(
                        announcement.getCreateTime() != null ? DATE_TIME_FORMATTER.format(announcement.getCreateTime())
                                : null);
                doc.setUpdateTime(
                        announcement.getUpdateTime() != null ? DATE_TIME_FORMATTER.format(announcement.getUpdateTime())
                                : null);
                announcementSearchRepository.save(doc);
                log.info("索引公告完成: {}", announcementId);
            }
        } catch (Exception e) {
            log.error("索引公告失败: {}", e.getMessage(), e);
            // 索引失败不影响主流程
        }
    }

    /**
     * 从Elasticsearch删除区域
     */
    @Override
    public void deleteAreaFromIndex(Long areaId) {
        try {
            studyAreaSearchRepository.deleteById(areaId);
            log.info("从索引删除区域完成: {}", areaId);
        } catch (Exception e) {
            log.error("从索引删除区域失败: {}", e.getMessage(), e);
            // 删除失败不影响主流程
        }
    }

    /**
     * 从Elasticsearch删除座位
     */
    @Override
    public void deleteSeatFromIndex(Long seatId) {
        try {
            seatSearchRepository.deleteById(seatId);
            log.info("从索引删除座位完成: {}", seatId);
        } catch (Exception e) {
            log.error("从索引删除座位失败: {}", e.getMessage(), e);
            // 删除失败不影响主流程
        }
    }

    /**
     * 从Elasticsearch删除公告
     */
    @Override
    public void deleteAnnouncementFromIndex(Long announcementId) {
        try {
            announcementSearchRepository.deleteById(announcementId);
            log.info("从索引删除公告完成: {}", announcementId);
        } catch (Exception e) {
            log.error("从索引删除公告失败: {}", e.getMessage(), e);
            // 删除失败不影响主流程
        }
    }

    /**
     * 从Elasticsearch删除指定区域的所有座位
     */
    @Override
    public void deleteSeatsByAreaFromIndex(Long areaId) {
        try {
            // 这里需要通过查询找到该区域的所有座位，然后逐个删除
            // 由于ElasticsearchRepository不支持批量删除，我们需要先查询再删除
            Pageable pageable = PageRequest.of(0, 1000);
            Page<SeatDocument> seats = seatSearchRepository.findByAreaId(areaId, pageable);
            if (seats != null && !seats.isEmpty()) {
                seatSearchRepository.deleteAll(seats.getContent());
                log.info("从索引删除区域的座位完成，区域ID: {}, 座位数量: {}", areaId, seats.getContent().size());
            }
        } catch (Exception e) {
            log.error("从索引删除区域的座位失败: {}", e.getMessage(), e);
            // 删除失败不影响主流程
        }
    }

    /**
     * 座位服务Feign客户端
     */
    @FeignClient(name = "seat-service", url = "http://localhost:8085")
    interface SeatServiceClient {

        @GetMapping("/seat/areas")
        Result<List<StudyArea>> getStudyAreas(@RequestParam(value = "status", required = false) Integer status);

        @GetMapping("/seat/areas/{id}")
        Result<StudyArea> getStudyAreaById(@PathVariable("id") Long id);

        @GetMapping("/seat/seats/{id}")
        Result<Seat> getSeatById(@PathVariable("id") Long id);

        @GetMapping("/seat/seats")
        Result<List<Seat>> getSeats(
                @RequestParam(value = "areaId", required = false) Long areaId,
                @RequestParam(value = "status", required = false) Integer status,
                @RequestParam(value = "page", required = false) Integer page,
                @RequestParam(value = "size", required = false) Integer size);

    }

    /**
     * 通知服务Feign客户端
     */
    @FeignClient(name = "notification-service", url = "http://localhost:8088")
    interface NotificationServiceClient {

        @GetMapping("/notification/announcements")
        Result<List<com.seig.common.domain.po.Announcement>> getAnnouncements();

        @GetMapping("/notification/announcements/{id}")
        Result<com.seig.common.domain.po.Announcement> getAnnouncementById(@PathVariable("id") Long id);

    }

    /**
     * 反馈服务Feign客户端
     */
    @FeignClient(name = "feedback-service", url = "http://localhost:8089")
    interface FeedbackServiceClient {

        @GetMapping("/feedback")
        Result<?> getFeedbacks(
                @RequestParam(value = "pageNum", required = false) Integer pageNum,
                @RequestParam(value = "pageSize", required = false) Integer pageSize,
                @RequestParam(value = "status", required = false) Integer status);

        @GetMapping("/feedback/search")
        Result<?> searchFeedback(
                @RequestParam(value = "keyword", required = true) String keyword,
                @RequestParam(value = "pageNum", required = false) Integer pageNum,
                @RequestParam(value = "pageSize", required = false) Integer pageSize);

    }

}
