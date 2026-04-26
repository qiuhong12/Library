package com.seig.notificationservice.client;

import com.seig.common.domain.vo.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "search-service")
public interface FeignSearchClient {

    /**
     * 索引单个公告到Elasticsearch
     */
    @PostMapping("/search/index/announcement/{id}")
    Result<Void> indexAnnouncement(@PathVariable("id") Long id);

    /**
     * 从Elasticsearch删除公告
     */
    @DeleteMapping("/search/index/announcement/{id}")
    Result<Void> deleteAnnouncementFromIndex(@PathVariable("id") Long id);

    /**
     * 索引所有数据到Elasticsearch
     */
    @PostMapping("/search/index-all")
    Result<Void> indexAllData();

}
