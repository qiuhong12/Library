package com.seig.searchservice.document;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

/**
 * 区域文档模型 - 用于Elasticsearch索引
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "study_area")
public class StudyAreaDocument {

    @Id
    @Field(type = FieldType.Long)
    private Long id;

    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String areaName;

    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String location;

    @Field(type = FieldType.Keyword)
    private String openTime;

    @Field(type = FieldType.Keyword)
    private String closeTime;

    @Field(type = FieldType.Integer)
    private Integer totalSeats;

    @Field(type = FieldType.Integer)
    private Integer availableSeats;

    @Field(type = FieldType.Integer)
    private Integer status;

    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String statusText;

    @Field(type = FieldType.Date, format = DateFormat.date_time_no_millis)
    private String createTime;

    @Field(type = FieldType.Date, format = DateFormat.date_time_no_millis)
    private String updateTime;

    /**
     * 获取区域状态文本
     */
    public static String getStatusText(Integer status) {
        switch (status) {
            case 1:
                return "开放";
            case 0:
                return "关闭";
            default:
                return "未知状态";
        }
    }
}
