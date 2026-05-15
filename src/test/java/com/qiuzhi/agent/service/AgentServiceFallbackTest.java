package com.qiuzhi.agent.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.qiuzhi.agent.mapper.ConversationMapper;
import com.qiuzhi.agent.mapper.ConversationMessageMapper;
import com.qiuzhi.agent.model.dto.AnalysisResponse;
import com.qiuzhi.agent.model.entity.AnalysisReportEntity;
import com.qiuzhi.agent.security.CurrentUser;
import com.qiuzhi.agent.util.JsonUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Method;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

class AgentServiceFallbackTest {

    @Test
    void rejectIrrelevantQuestion() throws Exception {
        AnalysisService analysisService = mock(AnalysisService.class);
        AgentToolService toolService = mock(AgentToolService.class);
        ConversationMapper conversationMapper = mock(ConversationMapper.class);
        ConversationMessageMapper messageMapper = mock(ConversationMessageMapper.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);

        AgentService agentService = new AgentService(
                analysisService,
                toolService,
                conversationMapper,
                messageMapper,
                new JsonUtils(new ObjectMapper()),
                redisTemplate,
                Optional.empty(),
                new AgentPromptService(),
                new AgentToolCallbacks(toolService)
        );

        Method method = AgentService.class.getDeclaredMethod("isIrrelevantQuestion", String.class);
        method.setAccessible(true);
        boolean result = (boolean) method.invoke(agentService, "帮我写情书");

        assertTrue(result);
    }
}
