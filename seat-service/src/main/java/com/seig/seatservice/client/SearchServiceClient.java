package com.seig.seatservice.client;

import com.seig.common.util.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 搜索服务Feign客户端
 */
@FeignClient(name = "search-service", url = "http://localhost:8081")
public interface SearchServiceClient {

    /**
     * 索引单个区域到Elasticsearch
     */
    @PostMapping("/search/index/area/{id}")
    Result<Void> indexArea(@PathVariable("id") Long id);

    /**
     * 索引单个座位到Elasticsearch
     */
    @PostMapping("/search/index/seat/{id}")
    Result<Void> indexSeat(@PathVariable("id") Long id);

    /**
     * 从Elasticsearch删除区域
     */
    @DeleteMapping("/search/index/area/{id}")
    Result<Void> deleteAreaFromIndex(@PathVariable("id") Long id);

    /**
     * 从Elasticsearch删除座位
     */
    @DeleteMapping("/search/index/seat/{id}")
    Result<Void> deleteSeatFromIndex(@PathVariable("id") Long id);

    /**
     * 从Elasticsearch删除指定区域的所有座位
     */
    @DeleteMapping("/search/index/seats/area/{id}")
    Result<Void> deleteSeatsByAreaFromIndex(@PathVariable("id") Long id);

}
