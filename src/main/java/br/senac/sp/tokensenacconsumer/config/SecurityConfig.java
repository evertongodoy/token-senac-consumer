package br.senac.sp.tokensenacconsumer.config;

import br.senac.sp.tokensenacconsumer.jwt.JwtAuthFilter;
import br.senac.sp.tokensenacconsumer.service.JwtValidatorService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public JwtAuthFilter jwtAuthFilter(JwtValidatorService validator) {
        return new JwtAuthFilter(validator);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        http.csrf(csrf -> csrf.disable());

        http.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/").permitAll()
                // exige escopo "acesso-aluno" mapeado como authority "SCOPE_acesso-aluno"
                .requestMatchers("/api/secure/**").hasAuthority("SCOPE_acesso-aluno")
                .anyRequest().authenticated()
        );

        return http.build();
    }
}
