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
 * 座位文档模型 - 用于Elasticsearch索引
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "seat_new")
public class SeatDocument {

    @Id
    @Field(type = FieldType.Long)
    private Long id;

    @Field(type = FieldType.Keyword)
    private String seatNumber;

    @Field(type = FieldType.Long)
    private Long areaId;

    @Field(type = FieldType.Integer)
    private Integer type;

    @Field(type = FieldType.Integer)
    private Integer status;

    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String typeText;

    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String statusText;

    @Field(type = FieldType.Text, analyzer = "ik_max_word")
    private String areaName;

    @Field(type = FieldType.Date, format = DateFormat.date_time_no_millis)
    private String createTime;

    @Field(type = FieldType.Date, format = DateFormat.date_time_no_millis)
    private String updateTime;

    /**
     * 获取座位类型文本
     */
    public static String getTypeText(Integer type) {
        switch (type) {
            case 1:
                return "普通座位";
            case 2:
                return "靠窗座位";
            case 3:
                return "安静座位";
            case 4:
                return "电源座位";
            case 5:
                return "小组讨论座";
            default:
                return "未知类型";
        }
    }

    /**
     * 获取座位状态文本
     */
    public static String getStatusText(Integer status) {
        switch (status) {
            case 1:
                return "可用";
            case 2:
                return "维修";
            case 3:
                return "不可用";
            case 4:
                return "关闭";
            default:
                return "未知状态";
        }
    }
}
