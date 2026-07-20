package pp.accountservice.configuration;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.MicrometerConsumerListener;
import org.springframework.kafka.core.MicrometerProducerListener;

@Configuration
public class KafkaMetricsConfiguration {

    @Bean
    public MicrometerConsumerListener<String, String> consumerMetrics(MeterRegistry registry) {
        return new MicrometerConsumerListener<>(registry);
    }

    @Bean
    public MicrometerProducerListener<String, String> producerMetrics(MeterRegistry registry) {
        return new MicrometerProducerListener<>(registry);
    }
}
