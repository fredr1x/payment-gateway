package pp.accountservice.configuration;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfiguration {

    @Bean
    public NewTopic fundsReservedTopic() {
        return TopicBuilder
                .name("funds.reserved")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic fundsReservationFailedTopic() {
        return TopicBuilder
                .name("funds.reservation.failed")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic fundsCreditedTopic() {
        return TopicBuilder
                .name("funds.credited")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic creditFailedTopic() {
        return TopicBuilder
                .name("credit.failed")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic fundsReleasedTopic() {
        return TopicBuilder
                .name("funds.released")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
