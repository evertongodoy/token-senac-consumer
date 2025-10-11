package br.senac.sp.tokensenacconsumer.config;

import br.senac.sp.tokensenacconsumer.jwt.JwtAuthFilter;
import br.senac.sp.tokensenacconsumer.service.JwtValidatorService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableConfigurationProperties(SecurityProps.class)
public class SecurityConfig {

    private final SecurityProps securityProps;

    public SecurityConfig(SecurityProps securityProps) {
        this.securityProps = securityProps;
    }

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
                .requestMatchers("/api/secure/**").hasAnyAuthority(requiredAuthorities()) //.hasAuthority("SCOPE_acesso-aluno")
                .anyRequest().authenticated()
        );

        return http.build();
    }

    /** Converte os escopos configurados para authorities no padrão "SCOPE_x". */
    private String[] requiredAuthorities() {
        return securityProps.getRequiredScopes()
                .stream()
                .map(scope -> scope.startsWith("SCOPE_") ? scope : "SCOPE_" + scope)
                .toArray(String[]::new);
    }

}
