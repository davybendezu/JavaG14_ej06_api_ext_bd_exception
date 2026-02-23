package com.demo.sunat.config;

import com.demo.sunat.clients.DecoletaErrorDecode;
import feign.codec.ErrorDecoder;
import tools.jackson.databind.ObjectMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignErrorConfig {

    @Bean
    ErrorDecoder errorDecoder() {
        return new DecoletaErrorDecode(new ObjectMapper());
    }
}
