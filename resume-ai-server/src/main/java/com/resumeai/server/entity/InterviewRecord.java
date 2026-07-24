package com.resumeai.server.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("interview_record")
public class InterviewRecord {
    @TableId
    private String sessionId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long resumeId;
    private String positionName;
    private String status;
    private Integer totalScore;
    private String sessionJson;
    private String reportJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
