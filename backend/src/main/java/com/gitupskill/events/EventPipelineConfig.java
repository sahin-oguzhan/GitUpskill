package com.gitupskill.events;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

@Configuration
public class EventPipelineConfig {

    @Bean
    DomainEventPublisher domainEventPublisher(
            ObjectProvider<KafkaTemplate<String, Object>> kafkaTemplateProvider,
            KafkaEventProperties properties,
            ActivityFeedService activityFeedService) {
        KafkaTemplate<String, Object> template = kafkaTemplateProvider.getIfAvailable();
        if (properties.isEnabled() && template != null) {
            return new KafkaDomainEventPublisher(template, properties);
        }
        return new InMemoryDomainEventPublisher(activityFeedService);
    }
}
