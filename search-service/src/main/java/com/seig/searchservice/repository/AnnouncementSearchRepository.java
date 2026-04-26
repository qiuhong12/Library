package com.seig.searchservice.repository;

import com.seig.searchservice.document.AnnouncementDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

/**
 * 公告搜索仓库
 */
public interface AnnouncementSearchRepository extends ElasticsearchRepository<AnnouncementDocument, Long> {

        /**
         * 根据标题或内容搜索公告
         */
        Page<AnnouncementDocument> findByTitleContainingOrContentContaining(String title, String content,
                        Pageable pageable);

        /**
         * 搜索已发布的公告
         */
        Page<AnnouncementDocument> findByIsPublishedAndTitleContainingOrIsPublishedAndContentContaining(
                        Integer isPublished1, String title, Integer isPublished2, String content, Pageable pageable);
}
