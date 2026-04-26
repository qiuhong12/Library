package com.seig.feedbackservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.domain.po.UserFeedback;
import com.seig.feedbackservice.document.FeedbackDocument;
import com.seig.feedbackservice.mapper.UserFeedbackMapper;
import com.seig.feedbackservice.repository.FeedbackSearchRepository;
import com.seig.feedbackservice.service.FeedbackService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class FeedbackServiceImpl implements FeedbackService {

    @Autowired
    private UserFeedbackMapper userFeedbackMapper;

    @Autowired
    private FeedbackSearchRepository feedbackSearchRepository;

    @Autowired
    private ElasticsearchOperations elasticsearchOperations;

    @Override
    public Page<UserFeedback> getFeedbackList(Integer pageNum, Integer pageSize) {
        Page<UserFeedback> page = new Page<>(pageNum, pageSize);
        QueryWrapper<UserFeedback> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("create_time");
        return userFeedbackMapper.selectPage(page, queryWrapper);
    }

    @Override
    public Page<UserFeedback> getMyFeedback(Long userId, Integer pageNum, Integer pageSize) {
        Page<UserFeedback> page = new Page<>(pageNum, pageSize);
        QueryWrapper<UserFeedback> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        return userFeedbackMapper.selectPage(page, queryWrapper);
    }

    @Override
    public UserFeedback getFeedbackById(Long id) {
        return userFeedbackMapper.selectById(id);
    }

    @Override
    @Transactional
    public UserFeedback createFeedback(UserFeedback feedback) {
        userFeedbackMapper.insert(feedback);

        // 重新查询以获取数据库自动生成的字段值
        UserFeedback savedFeedback = userFeedbackMapper.selectById(feedback.getId());

        try {
            indexFeedback(savedFeedback);
        } catch (Exception e) {
            log.error("索引反馈到Elasticsearch失败", e);
        }

        return savedFeedback;
    }

    @Override
    @Transactional
    public boolean updateFeedback(Long id, UserFeedback feedback) {
        feedback.setId(id);
        int rows = userFeedbackMapper.updateById(feedback);

        if (rows > 0) {
            try {
                indexFeedback(feedback);
            } catch (Exception e) {
                log.error("更新Elasticsearch索引失败", e);
            }
        }

        return rows > 0;
    }

    @Override
    @Transactional
    public boolean replyFeedback(Long id, Long adminId, String replyContent) {
        UserFeedback feedback = userFeedbackMapper.selectById(id);
        if (feedback == null) {
            return false;
        }

        feedback.setHandlerId(adminId);
        feedback.setReplyContent(replyContent);
        feedback.setStatus(3);
        feedback.setReplyTime(java.time.LocalDateTime.now());

        int rows = userFeedbackMapper.updateById(feedback);

        if (rows > 0) {
            try {
                indexFeedback(feedback);
            } catch (Exception e) {
                log.error("更新Elasticsearch索引失败", e);
            }
        }

        return rows > 0;
    }

    @Override
    @Transactional
    public boolean updateStatus(Long id, Integer status) {
        UserFeedback feedback = new UserFeedback();
        feedback.setId(id);
        feedback.setStatus(status);

        int rows = userFeedbackMapper.updateById(feedback);

        if (rows > 0) {
            UserFeedback updated = userFeedbackMapper.selectById(id);
            try {
                indexFeedback(updated);
            } catch (Exception e) {
                log.error("更新Elasticsearch索引失败", e);
            }
        }

        return rows > 0;
    }

    @Override
    @Transactional
    public boolean deleteFeedback(Long id) {
        int rows = userFeedbackMapper.deleteById(id);

        if (rows > 0) {
            try {
                feedbackSearchRepository.deleteById(id);
                log.info("已从Elasticsearch删除反馈: {}", id);
            } catch (Exception e) {
                log.error("从Elasticsearch删除反馈失败", e);
            }
        }

        return rows > 0;
    }

    @Override
    public void indexFeedback(UserFeedback feedback) {
        try {
            FeedbackDocument document = FeedbackDocument.fromEntity(feedback);
            feedbackSearchRepository.save(document);
            log.info("反馈已索引到Elasticsearch: id={}", feedback.getId());
        } catch (Exception e) {
            log.error("索引反馈到Elasticsearch失败", e);
            throw new RuntimeException("索引失败", e);
        }
    }

    @Override
    public Page<UserFeedback> searchFeedback(String keyword, Integer pageNum, Integer pageSize) {
        try {
            log.info("从Elasticsearch搜索反馈: keyword={}", keyword);

            org.springframework.data.domain.Pageable pageable = PageRequest.of(pageNum - 1, pageSize);

            org.springframework.data.domain.Page<FeedbackDocument> contentResults = feedbackSearchRepository
                    .findByContentContaining(keyword, pageable);

            org.springframework.data.domain.Page<FeedbackDocument> typeResults = feedbackSearchRepository
                    .findByFeedbackTypeContaining(keyword, pageable);

            List<UserFeedback> feedbackList = new ArrayList<>();
            for (FeedbackDocument doc : contentResults.getContent()) {
                feedbackList.add(doc.toEntity());
            }
            for (FeedbackDocument doc : typeResults.getContent()) {
                if (!feedbackList.contains(doc.toEntity())) {
                    feedbackList.add(doc.toEntity());
                }
            }

            Page<UserFeedback> page = new Page<>(pageNum, pageSize);
            page.setRecords(feedbackList);
            page.setTotal(contentResults.getTotalElements() + typeResults.getTotalElements());

            return page;
        } catch (Exception e) {
            log.error("从Elasticsearch搜索反馈失败", e);
            throw new RuntimeException("搜索失败", e);
        }
    }

    @Override
    public long getPendingFeedbackCount() {
        // 查询状态为待处理的反馈数量
        QueryWrapper<UserFeedback> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("status", 1); // 1表示待处理
        return userFeedbackMapper.selectCount(queryWrapper);
    }
}
