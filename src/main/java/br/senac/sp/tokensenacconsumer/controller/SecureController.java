package br.senac.sp.tokensenacconsumer.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/secure")
public class SecureController {

    // Exemplo de endpoint protegido por scope
    @GetMapping("/ping")
    public Map<String, Object> ping(Authentication auth) {
        return Map.of(
                "message", "pong",
                "user", auth != null ? auth.getName() : "anonymous",
                "time", Instant.now().toString()
        );
    }
}
/* exemplo token nubank
eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCIsImtpZCI6Ii0yMDIzMDYwMjYxIn0.eyJhdWQiOiJvdGhlci5udS1jbGkiLCJpZGVudGl0eS1pZCI6Im51cm46bnU6aWRtLXN0YWdpbmc6aWRlbnRpdHk6dXVpZDpmYWU3ODU3Mi0yMzNkLTM5MTktYjI5Ni02NjNjNTVhOTM2ZDYiLCJzdWIiOiJmZXJuYW5kby5yZXNlbmRlQG51YmFuay53b3JsZCIsImlzcyI6Imh0dHBzOi8vd3d3LmlzdC5udWJhbmsud29ybGQiLCJleHAiOjE3NDQxNDQyMzIsInNjb3BlIjoiYWQtaG9jLXF1ZXJ5IGFkbWluIGF1dGgvYWRtaW4gYXV0aC9lbXBsb3llZSBhdXRoL3dvcmtmb3JjZSBjYXNpbm8tcm95YWxlLWJnLWNoZWNrLWVkaXQgY2FzaW5vLXJveWFsZS1iZy1jaGVjay12aWV3IGNhc2luby1yb3lhbGUtdXNlciBkcm9nb24tYWRtaW4gZHJvZ29uLXVzZXIgZXhwZW5zZS1wb3J0YWwtYWRtaW4gZXhwZW5zZS1wb3J0YWwtYmZmIGV4cGVuc2UtcG9ydGFsLXVzZXIgaXRzeXMtbWFuYWdlbWVudC1hZG1pbiBsYXMtdmVnYXMtYWRtaW4gbGlmdC9lbXBsb3llZSBsdXRoZXItYWRtaW4gbWFudGlxdWVpcmEtcmVhZCBudS12ZXJpLWd1YXJkLWFnZW50LXJlYWQgbnUtdmVyaS1ndWFyZC1hZ2VudC13cml0ZSBwcm9jdXJlbWVudC1hcmVhLWFwcHJvdmVyIHZldC1jbyB2ZXQtdGFvcHMgdmV0LXVzZXIiLCJqdGkiOiJkdzZoajFhQ3QzaTdXZFdtNS01bDJnIiwib3JnLW5hbWUiOiJ3b3JsZHdpZGUiLCJ2ZXJzaW9uIjoiMiIsImJyYW5jaCI6Im51YmFua2VyIiwiaWF0IjoxNzQzNTM5NDMyfQ.xKDXm9TK50zKNZX7cIkFFo8KlsJ9HMeG-FnRqocbsiWYoYwEV-6LyhwKi-82yMkMVnnY9Qz6bD-jcqglG0TExOFIXpCgnqtloh6CtWxeIPMLytDUmqueNfLrD4iLAI6Z07J6ZMw1SrVGRrSIsdjF_daFMiTGfg5qx5zBiCUrKtwbtPv3H9cC2e2uHerpgk8ZBa7K5EM0kpfXsEe_07PvRxvYu10ol7kM2bT4x2hnD2hMG4m9GLueizDpxBHZoeBkYr55W73B7onBBM5yHcoP4JaFVQFE8an_3kZMFAATNWtpOdJEW0Q49Np1VAc2T7htTNa67HDLGEVyYzFnShIWxw
 */