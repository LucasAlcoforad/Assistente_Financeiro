package br.com.assistente.infrastructure.config;

import br.com.assistente.domain.service.CalculadoraFinanceira;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CalculadoraConfig {

    @Bean
    public CalculadoraFinanceira calculadoraFinanceira() {
        return new CalculadoraFinanceira();
    }
}
