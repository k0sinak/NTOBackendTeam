package ru.nto.team

import com.fasterxml.jackson.databind.DeserializationFeature
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class StrictJsonBodyConfiguration {
    @Bean
    fun rejectTrailingJsonTokens() = Jackson2ObjectMapperBuilderCustomizer { builder ->
        builder.featuresToEnable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
    }
}
