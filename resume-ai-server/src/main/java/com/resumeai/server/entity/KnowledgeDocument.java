package com.resumeai.server.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("knowledge_document")
public class KnowledgeDocument {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;
    private String sourceName;
    private String category;
    private String contentHash;
    private Integer documentVersion;
    private Integer chunkCount;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
