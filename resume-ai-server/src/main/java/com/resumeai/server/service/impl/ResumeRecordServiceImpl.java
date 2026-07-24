package com.resumeai.server.service.impl;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.resumeai.server.entity.ResumeRecord;
import com.resumeai.server.mapper.ResumeRecordMapper;
import com.resumeai.server.service.ResumeRecordService;
import org.springframework.stereotype.Service;



@Service
public class ResumeRecordServiceImpl
        extends ServiceImpl<ResumeRecordMapper, ResumeRecord>
        implements ResumeRecordService {


}