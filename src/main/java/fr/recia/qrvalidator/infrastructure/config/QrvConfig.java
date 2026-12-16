package fr.recia.qrvalidator.infrastructure.config;

import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(QrvProperties.class)
public class QrvConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
