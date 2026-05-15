package com.qiuzhi.agent.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String jwtSecret;
    private long jwtExpireHours;
    private String storagePath;
    private String frontendOrigin;
    private String aiBaseUrl;
    private String aiApiKey;
    private String aiModel;
}
