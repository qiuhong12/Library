package com.seig.feedbackservice.document;

import com.seig.common.domain.po.UserFeedback;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "user_feedback")
public class FeedbackDocument {

    @Id
    private Long id;

    @Field(type = FieldType.Long)
    private Long userId;

    @Field(type = FieldType.Keyword)
    private String feedbackType;

    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String content;

    @Field(type = FieldType.Keyword)
    private String contactInfo;

    @Field(type = FieldType.Integer)
    private Integer status;

    @Field(type = FieldType.Keyword)
    private String processNumber;

    @Field(type = FieldType.Long)
    private Long handlerId;

    @Field(type = FieldType.Text)
    private String replyContent;

    @Field(type = FieldType.Date)
    private String replyTime;

    @Field(type = FieldType.Date)
    private String createTime;

    @Field(type = FieldType.Date)
    private String updateTime;

    public static FeedbackDocument fromEntity(UserFeedback feedback) {
        FeedbackDocument document = new FeedbackDocument();
        document.setId(feedback.getId());
        document.setUserId(feedback.getUserId());
        document.setFeedbackType(feedback.getFeedbackType());
        document.setContent(feedback.getContent());
        document.setContactInfo(feedback.getContactInfo());
        document.setStatus(feedback.getStatus());
        document.setProcessNumber(feedback.getProcessNumber());
        document.setHandlerId(feedback.getHandlerId());
        document.setReplyContent(feedback.getReplyContent());
        document.setReplyTime(feedback.getReplyTime() != null ? feedback.getReplyTime().toString() : null);
        document.setCreateTime(feedback.getCreateTime() != null ? feedback.getCreateTime().toString() : null);
        document.setUpdateTime(feedback.getUpdateTime() != null ? feedback.getUpdateTime().toString() : null);
        return document;
    }

    public UserFeedback toEntity() {
        UserFeedback feedback = new UserFeedback();
        feedback.setId(id);
        feedback.setUserId(userId);
        feedback.setFeedbackType(feedbackType);
        feedback.setContent(content);
        feedback.setContactInfo(contactInfo);
        feedback.setStatus(status);
        feedback.setProcessNumber(processNumber);
        feedback.setHandlerId(handlerId);
        feedback.setReplyContent(replyContent);
        if (replyTime != null) {
            feedback.setReplyTime(java.time.LocalDateTime.parse(replyTime));
        }
        if (createTime != null) {
            feedback.setCreateTime(java.time.LocalDateTime.parse(createTime));
        }
        if (updateTime != null) {
            feedback.setUpdateTime(java.time.LocalDateTime.parse(updateTime));
        }
        return feedback;
    }
}
