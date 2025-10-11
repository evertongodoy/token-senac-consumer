package br.senac.sp.tokensenacconsumer.service;

import br.senac.sp.tokensenacconsumer.config.SecurityProps;
import br.senac.sp.tokensenacconsumer.utils.PemUtils;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.time.Instant;
import java.util.*;

@Service
public class JwtValidatorService {

    private final String issuer;
//    private final String requiredScope;
//    private final String acceptSub; // opcional
    private final long clockSkewSeconds;
    private final RSAPublicKey publicKey;

    private final SecurityProps securityProps;

    public JwtValidatorService(
            @Value("${app.jwt.issuer}") String issuer,
//            @Value("${app.jwt.required-scope}") String requiredScope,
//            @Value("${app.jwt.accept-sub:}") String acceptSub,
            @Value("${app.jwt.clock-skew-seconds:30}") long clockSkewSeconds,
            @Value("${app.jwt.public-key-path}") String publicKeyPath,
            SecurityProps securityProps
    ) {
        this.issuer = Objects.requireNonNull(issuer);
//        this.requiredScope = Objects.requireNonNull(requiredScope);
//        this.acceptSub = acceptSub == null ? "" : acceptSub;
        this.clockSkewSeconds = clockSkewSeconds;
        PublicKey pk = PemUtils.readPublicKeyFromPem(publicKeyPath);
        this.publicKey = (RSAPublicKey) pk;
        this.securityProps = securityProps;
        System.out.println("ss");
    }

    public ValidatedToken validate(String bearerToken) throws TokenInvalidException {
        String token = stripBearer(bearerToken);

        SignedJWT jwt = parse(token);
        verifySignature(jwt);
        JWTClaimsSet claims = validateClaims(jwt);

        // Extrair scopes
        Set<String> scopes = extractScopes(claims);


        var scopesRequeried = Optional.ofNullable(securityProps.getRequiredScopes())
                .orElseGet(Collections::emptyList);

        // Verificar escopo exigido
//        if (!scopes.contains(requiredScope)) {
//            throw new TokenInvalidException(403, "Insufficient scope. Required: " + requiredScope);
//        }
        // Se houver escopos configurados, exigir que o token tenha pelo menos UM deles
        if (!scopesRequeried.isEmpty() && !hasAnyRequiredScope(scopes, scopesRequeried)) {
            String requiredStr = String.join(", ", scopesRequeried);
            throw new TokenInvalidException(403, "Insufficient scope. Required (any): " + requiredStr);
        }

        String subject = claims.getSubject();
        return new ValidatedToken(token, subject, scopes, claims.getExpirationTime().toInstant());
    }

    private String stripBearer(String auth) throws TokenInvalidException {
        if (auth == null || auth.isBlank())
            throw new TokenInvalidException(401, "Missing Authorization header");
        String lower = auth.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("bearer "))
            throw new TokenInvalidException(401, "Authorization header must start with Bearer");
        return auth.substring(7).trim();
    }

    private SignedJWT parse(String token) throws TokenInvalidException {
        try {
            return SignedJWT.parse(token);
        } catch (ParseException e) {
            throw new TokenInvalidException(401, "Malformed JWT");
        }
    }

    private void verifySignature(SignedJWT jwt) throws TokenInvalidException {
        try {
            JWSHeader h = jwt.getHeader();
            // Garante RS256
            if (h.getAlgorithm() == null || !"RS256".equals(h.getAlgorithm().getName())) {
                throw new TokenInvalidException(401, "Unsupported alg (expect RS256)");
            }
            RSASSAVerifier verifier = new RSASSAVerifier(publicKey);
            if (!jwt.verify(verifier)) {
                throw new TokenInvalidException(401, "Invalid signature");
            }
        } catch (JOSEException e) {
            throw new TokenInvalidException(401, "Signature verification error");
        }
    }

    private JWTClaimsSet validateClaims(SignedJWT jwt) throws TokenInvalidException {
        try {
            JWTClaimsSet c = jwt.getJWTClaimsSet();
            Instant now = Instant.now();

            // iss
            if (c.getIssuer() == null || !issuer.equals(c.getIssuer()))
                throw new TokenInvalidException(401, "Invalid issuer");

//            // sub (opcional, só se configurado)
//            if (!acceptSub.isBlank() && !acceptSub.equals(c.getSubject()))
//                throw new TokenInvalidException(401, "Invalid subject");

            // exp
            Date exp = c.getExpirationTime();
            if (exp == null) throw new TokenInvalidException(401, "Missing exp");
            if (now.isAfter(exp.toInstant().plusSeconds(clockSkewSeconds)))
                throw new TokenInvalidException(401, "Token expired");

            // nbf (se existir)
            Date nbf = c.getNotBeforeTime();
            if (nbf != null && now.isBefore(nbf.toInstant().minusSeconds(clockSkewSeconds)))
                throw new TokenInvalidException(401, "Token not yet valid");

            return c;
        } catch (ParseException e) {
            throw new TokenInvalidException(401, "Invalid claims");
        }
    }

    private Set<String> extractScopes(JWTClaimsSet claims) {
        Object scopeClaim = claims.getClaim("scope");
        if (scopeClaim == null) return Collections.emptySet();

        if (scopeClaim instanceof String s) {
            // pode ser espaço ou vírgula; aqui consideramos espaço
            String[] parts = s.split("[\\s,]+");
            return new HashSet<>(Arrays.asList(parts));
        }
        if (scopeClaim instanceof List<?> list) {
            Set<String> scopes = new HashSet<>();
            for (Object o : list) {
                if (o != null) scopes.add(o.toString());
            }
            return scopes;
        }
        return Collections.singleton(scopeClaim.toString());
    }

    // --------- Tipos auxiliares ---------
    public static class ValidatedToken {
        public final String raw;
        public final String subject;
        public final Set<String> scopes;
        public final Instant expiresAt;

        public ValidatedToken(String raw, String subject, Set<String> scopes, Instant expiresAt) {
            this.raw = raw;
            this.subject = subject;
            this.scopes = scopes;
            this.expiresAt = expiresAt;
        }
    }

    public static class TokenInvalidException extends Exception {
        public final int status;
        public TokenInvalidException(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    /** Verifica se o token possui pelo menos um dos escopos configurados. */
    private boolean hasAnyRequiredScope(Set<String> tokenScopes, List<String> requiredScopesCfg) {
        if (tokenScopes == null || tokenScopes.isEmpty()) return false;

        // Normaliza tudo para lower-case
        Set<String> tokenScopesLc = new HashSet<>();
        for (String s : tokenScopes) {
            if (s != null) tokenScopesLc.add(s.toLowerCase(Locale.ROOT));
        }

        for (String req : requiredScopesCfg) {
            if (req != null && tokenScopesLc.contains(req.toLowerCase(Locale.ROOT))) {
                return true; // bateu pelo menos um
            }
        }
        return false;
    }


}
