package com.seig.searchservice.document;

import lombok.Data;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.DateFormat;

import java.time.LocalDateTime;

/**
 * 公告文档类
 */
@Data
@Document(indexName = "announcement")
public class AnnouncementDocument {
    private Long id;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String title;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String content;

    @Field(type = FieldType.Date, format = DateFormat.date_time_no_millis)
    private String publishTime;

    @Field(type = FieldType.Keyword)
    private String effectiveScope;

    private String targetAreaIds;

    private Integer isPublished;

    private Long publisherId;

    @Field(type = FieldType.Date, format = DateFormat.date_time_no_millis)
    private String createTime;

    @Field(type = FieldType.Date, format = DateFormat.date_time_no_millis)
    private String updateTime;

    /**
     * 获取有效范围文本
     */
    public String getEffectiveScopeText() {
        if ("ALL".equals(effectiveScope)) {
            return "全体";
        } else if ("AREA".equals(effectiveScope)) {
            return "区域";
        }
        return effectiveScope;
    }

    /**
     * 获取发布状态文本
     */
    public String getPublishedStatusText() {
        return isPublished != null && isPublished == 1 ? "已发布" : "未发布";
    }
}
