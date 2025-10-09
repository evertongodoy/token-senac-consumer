package br.senac.sp.tokensenacconsumer.utils;

import org.springframework.core.io.ClassPathResource;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public final class PemUtils {
    private PemUtils() {}

    public static PublicKey readPublicKeyFromPem(String classpathLocation) {
        try {
            ClassPathResource r = new ClassPathResource(classpathLocation);
            if (!r.exists()) throw new IllegalStateException("Public key not found: " + classpathLocation);
            try (InputStream is = r.getInputStream()) {
                String pem = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                String clean = pem
                        .replace("-----BEGIN PUBLIC KEY-----", "")
                        .replace("-----END PUBLIC KEY-----", "")
                        .replaceAll("\\s", "");
                byte[] der = Base64.getDecoder().decode(clean);
                X509EncodedKeySpec spec = new X509EncodedKeySpec(der);
                KeyFactory kf = KeyFactory.getInstance("RSA");
                return kf.generatePublic(spec);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load public key: " + e.getMessage(), e);
        }
    }
}
