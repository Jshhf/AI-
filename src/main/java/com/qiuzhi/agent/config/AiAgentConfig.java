package com.qiuzhi.agent.config;

import io.micrometer.observation.ObservationRegistry;
import java.util.Optional;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class AiAgentConfig {

    @Bean
    public Optional<ChatClient> optionalChatClient(AppProperties appProperties) {
        if (!StringUtils.hasText(appProperties.getAiBaseUrl())
                || !StringUtils.hasText(appProperties.getAiApiKey())
                || !StringUtils.hasText(appProperties.getAiModel())) {
            return Optional.empty();
        }

        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(appProperties.getAiBaseUrl())
                .apiKey(appProperties.getAiApiKey())
                .restClientBuilder(RestClient.builder())
                .webClientBuilder(WebClient.builder())
                .build();

        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(appProperties.getAiModel())
                .temperature(0.2d)
                .internalToolExecutionEnabled(true)
                .build();

        OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(options)
                .observationRegistry(ObservationRegistry.NOOP)
                .build();

        return Optional.of(ChatClient.create(chatModel));
    }
}
