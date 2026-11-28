package br.com.alexandrosaldan.lanchonete_automatizada.infrastructure.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/produtos", "/produtos/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/produtos").hasRole("GERENTE")
                        .requestMatchers(HttpMethod.PATCH, "/produtos/*/disponivel").hasRole("GERENTE")
                        .requestMatchers(HttpMethod.GET, "/mesas/*").hasAnyRole("GERENTE", "ATENDENTE")
                        .requestMatchers(HttpMethod.PATCH, "/mesas/*/ocupar", "/mesas/*/liberar").hasAnyRole("GERENTE", "ATENDENTE")
                        .requestMatchers(HttpMethod.GET, "/cozinha/fila").hasAnyRole("GERENTE", "COZINHA")
                        .requestMatchers(HttpMethod.PATCH, "/cozinha/itens/*/iniciar", "/cozinha/itens/*/pronto").hasAnyRole("GERENTE", "COZINHA")
                        .requestMatchers(HttpMethod.PATCH, "/cozinha/itens/*/entregar").hasAnyRole("GERENTE", "ATENDENTE", "COZINHA")
                        .requestMatchers(HttpMethod.POST, "/comandas/sessao/abrir", "/comandas/subcomanda/adicionar", "/comandas/item/lancar").hasAnyRole("GERENTE", "ATENDENTE")
                        .requestMatchers(HttpMethod.GET, "/comandas/sessao/*/extrato").hasAnyRole("GERENTE", "ATENDENTE")
                        .requestMatchers(HttpMethod.GET, "/pagamentos/subcomandas/*").hasAnyRole("GERENTE", "ATENDENTE")
                        .requestMatchers(HttpMethod.PATCH, "/pagamentos/subcomandas/*/iniciar").hasAnyRole("GERENTE", "ATENDENTE")
                        .requestMatchers(HttpMethod.PATCH, "/pagamentos/subcomandas/*/confirmar").hasRole("GERENTE")
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").hasRole("GERENTE")
                        .requestMatchers(HttpMethod.POST, "/funcionarios").hasRole("GERENTE")
                        .requestMatchers(HttpMethod.GET, "/funcionarios", "/funcionarios/*").hasRole("GERENTE")
                        .anyRequest().denyAll()
                )
                .csrf(csrf -> csrf.spa())
                .httpBasic(withDefaults())
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
