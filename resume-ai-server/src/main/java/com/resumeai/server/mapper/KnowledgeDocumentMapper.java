package com.resumeai.server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.resumeai.server.entity.KnowledgeDocument;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface KnowledgeDocumentMapper extends BaseMapper<KnowledgeDocument> {
}
