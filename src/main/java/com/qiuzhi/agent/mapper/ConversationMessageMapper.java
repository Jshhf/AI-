package com.qiuzhi.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qiuzhi.agent.model.entity.ConversationMessageEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ConversationMessageMapper extends BaseMapper<ConversationMessageEntity> {
}

