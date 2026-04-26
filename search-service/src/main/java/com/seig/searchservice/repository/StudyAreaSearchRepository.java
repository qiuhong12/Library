package com.seig.searchservice.repository;

import com.seig.searchservice.document.StudyAreaDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

/**
 * 区域搜索仓库 - 用于Elasticsearch操作
 */
@Repository
public interface StudyAreaSearchRepository extends ElasticsearchRepository<StudyAreaDocument, Long> {

    /**
     * 根据区域名称搜索
     */
    Page<StudyAreaDocument> findByAreaNameContaining(String areaName, Pageable pageable);

    /**
     * 根据位置搜索
     */
    Page<StudyAreaDocument> findByLocationContaining(String location, Pageable pageable);

    /**
     * 根据区域名称或位置搜索
     */
    Page<StudyAreaDocument> findByAreaNameContainingOrLocationContaining(String areaName, String location, Pageable pageable);

    /**
     * 根据区域状态搜索
     */
    Page<StudyAreaDocument> findByStatus(Integer status, Pageable pageable);

}
