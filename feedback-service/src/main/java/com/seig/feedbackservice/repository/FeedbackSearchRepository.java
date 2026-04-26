package com.seig.feedbackservice.repository;

import com.seig.feedbackservice.document.FeedbackDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FeedbackSearchRepository extends ElasticsearchRepository<FeedbackDocument, Long> {

    Page<FeedbackDocument> findByContentContaining(String content, Pageable pageable);

    Page<FeedbackDocument> findByFeedbackTypeContaining(String feedbackType, Pageable pageable);
}
