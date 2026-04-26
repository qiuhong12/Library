package com.seig.feedbackservice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.seig.common.domain.po.UserFeedback;

public interface FeedbackService {

    Page<UserFeedback> getFeedbackList(Integer pageNum, Integer pageSize);

    Page<UserFeedback> getMyFeedback(Long userId, Integer pageNum, Integer pageSize);

    UserFeedback getFeedbackById(Long id);

    UserFeedback createFeedback(UserFeedback feedback);

    boolean updateFeedback(Long id, UserFeedback feedback);

    boolean replyFeedback(Long id, Long adminId, String replyContent);

    boolean updateStatus(Long id, Integer status);

    boolean deleteFeedback(Long id);

    void indexFeedback(UserFeedback feedback);

    Page<UserFeedback> searchFeedback(String keyword, Integer pageNum, Integer pageSize);

    long getPendingFeedbackCount();
}
