package com.mpeda.app.config;

import jakarta.annotation.PostConstruct;
import kong.unirest.Unirest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UnirestConfig {
    @Value("${msg91.noproxy}")
    boolean bypassProxy;

    @PostConstruct
    public void setup() {

        // Disable SSL verification if you trust MSG91 environment
        Unirest.config().verifySsl(false);

        // Disable proxy only if configured
        if (bypassProxy) {
            Unirest.config().proxy(null);
        }
    }
}
