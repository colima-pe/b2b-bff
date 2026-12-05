package com.colima.bff.config;

import com.colima.bff.client.DefaultOmsClient;
import com.colima.bff.client.OmsClient;
import com.colima.bff.client.OmsQueryApi;
import com.colima.bff.service.ServiceTokenIssuer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(OmsClientProperties.class)
class OmsClientConfig {

    // Each instance has its own group, so it sees every reply and keeps the ones it asked for
    @Bean
    ReplyingKafkaTemplate<String, String, String> omsKafkaTemplate(
            ProducerFactory<String, String> producers, ConsumerFactory<String, String> consumers,
            OmsClientProperties properties) {
        ContainerProperties container = new ContainerProperties(properties.replyTopic());
        container.setGroupId("b2b-bff-replies-" + UUID.randomUUID());
        ReplyingKafkaTemplate<String, String, String> template =
                new ReplyingKafkaTemplate<>(producers, new ConcurrentMessageListenerContainer<>(consumers, container));
        template.setSharedReplyTopic(true);
        return template;
    }

    @Bean
    OmsClient omsClient(RestClient.Builder builder, OmsClientProperties properties, ServiceTokenIssuer tokens,
                        ReplyingKafkaTemplate<String, String, String> kafka, JsonMapper json) {
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(properties.readTimeout());
        RestClient client = builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requests)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().setBearerAuth(tokens.issue(properties.audience(), properties.scope()));
                    return execution.execute(request, body);
                })
                .build();
        OmsQueryApi queries = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client))
                .build()
                .createClient(OmsQueryApi.class);
        return new DefaultOmsClient(kafka, queries, json, properties.commandTopic(), properties.replyTimeout());
    }
}
