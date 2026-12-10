package com.colima.bff.config;

import com.colima.bff.service.ServiceTokenProvider;
import com.colima.bff.client.CctClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.net.http.HttpClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CctClientProperties.class)
class CctClientConfig {

    // Every request carries a token that only b2b-cct accepts
    @Bean
    CctClient cctClient(RestClient.Builder builder, CctClientProperties properties, ServiceTokenProvider tokens) {
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(properties.readTimeout());
        RestClient client = builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requests)
                .requestInterceptor(new BearerInterceptor(tokens, properties.audience(), properties.scope()))
                .build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client))
                .build()
                .createClient(CctClient.class);
    }
}
