package br.senac.sp.tokensenacconsumer.jwt;

import br.senac.sp.tokensenacconsumer.service.JwtValidatorService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.stream.Collectors;

public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtValidatorService validator;

    public JwtAuthFilter(JwtValidatorService validator) {
        this.validator = validator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        final String auth = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (auth == null || auth.isBlank()) {
            // Sem header -> segue a SecurityConfig exigirá auth nas rotas protegidas
            chain.doFilter(request, response);
            return;
        }

        try {
            var vt = validator.validate(auth);

            // Converte scopes em authorities estilo "SCOPE_x"
            var authorities = vt.scopes.stream()
                    .map(s -> new SimpleGrantedAuthority("SCOPE_" + s))
                    .collect(Collectors.toSet());

            var authentication = new UsernamePasswordAuthenticationToken(
                    vt.subject != null ? vt.subject : "anonymous",
                    null,
                    authorities
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
            chain.doFilter(request, response);

        } catch (JwtValidatorService.TokenInvalidException ex) {
            response.setStatus(ex.status);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"" + ex.getMessage() + "\"}");
        }
    }
}
