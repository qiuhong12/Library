// common/src/main/java/com/seig/common/domain/vo/Result.java
package com.seig.common.domain.vo;

import lombok.Data;

@Data
public class Result<T> {
    private Integer code;
    private String message;
    private T data;
}