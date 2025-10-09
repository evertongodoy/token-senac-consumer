# token-senac-consumer

O **token-senac-consumer** é um microserviço **Spring Boot 3.4.3 / Java 17** que consome tokens JWT gerados pelo projeto `token-senac` e realiza sua **validação** antes de permitir acesso a endpoints protegidos.

---

## 🧱 Arquitetura e Fluxo

1. O serviço `token-senac` gera tokens JWT assinados com RS256.
2. O `token-senac-consumer`:
   - Obtém a chave pública (`/api/token/public-key`).
   - Valida assinatura, expiração e escopo do token.
   - Autoriza a requisição se o token for válido.

### Fluxo Simplificado

```mermaid
sequenceDiagram
  participant Cliente
  participant TokenSenac as token-senac
  participant Consumer as token-senac-consumer
  participant API as legendary-video-library

  Cliente->>TokenSenac: POST /api/token (gera JWT RS256)
  TokenSenac-->>Cliente: Retorna JWT
  Cliente->>Consumer: GET /api/secure-endpoint (Bearer <JWT>)
  Consumer->>TokenSenac: GET /api/token/public-key
  Consumer->>Consumer: Valida assinatura e escopo do JWT
  Consumer-->>Cliente: Retorna dados autorizados
```

---

## 📂 Estrutura do Projeto

```
token-senac-consumer/
├── pom.xml
├── src/main/java/br/senac/sp/tokensenacconsumer/
│   ├── TokenSenacConsumerApplication.java
│   ├── controller/
│   │   ├── SecureController.java
│   │   └── response/MessageResponse.java
│   ├── security/
│   │   ├── JwtValidator.java
│   │   └── PublicKeyProvider.java
│   ├── service/
│   │   └── TokenService.java
│   └── config/
│       └── WebSecurityConfig.java
└── src/main/resources/
    ├── application.yml
    └── keys/
        └── public.pem
```

---

## ⚙️ Configuração

```yaml
server:
  port: 8081

spring:
  application:
    name: token-senac-consumer

token:
  issuer: "jwt-rs256-service"
  public-key-path: "keys/public.pem"
  valid-scope: "consulta-videos"
  remote-public-key-url: "http://localhost:8080/api/token/public-key"
```

---

## 🧩 Classes e Responsabilidades

### `TokenSenacConsumerApplication`
Classe principal anotada com `@SpringBootApplication`.

### `controller/SecureController`
Endpoint protegido `/api/secure-endpoint`.
- Extrai o token do header `Authorization`.
- Chama `TokenService.validateToken(token)`.
- Retorna `200 OK` se válido, ou `401 Unauthorized` se inválido.

### `service/TokenService`
Valida assinatura e escopo do JWT usando `JwtValidator`.

### `security/JwtValidator`
Validação RS256:
```java
var claims = Jwts.parser()
    .verifyWith(publicKey)
    .build()
    .parseSignedClaims(jwt)
    .getPayload();
```

### `security/PublicKeyProvider`
Carrega a chave pública (`public.pem`) do classpath ou busca via HTTP do `token-senac`.

### `config/WebSecurityConfig`
Configura a segurança global via `SecurityFilterChain`.

---

## 🔑 Certificados e Chaves

### Chave Pública
O `token-senac-consumer` usa a chave pública RSA do `token-senac` para validação.

Gerar novamente:
```bash
openssl rsa -pubout -in private_pkcs8.pem -out public.pem
```

### Certificado HTTPS (opcional)
```bash
keytool -genkeypair -alias token-senac-consumer -keyalg RSA -storetype PKCS12 -keystore consumer.p12 -storepass changeit -validity 365
```

Ativar HTTPS no `application.yml`:
```yaml
server:
  port: 8444
  ssl:
    enabled: true
    key-store: classpath:consumer.p12
    key-store-type: PKCS12
    key-store-password: changeit
```

---

## 🚀 Execução

```bash
mvn clean package
java -jar target/token-senac-consumer-0.0.1-SNAPSHOT.jar
```

Servidor disponível em `http://localhost:8081`.

---

## 🧪 Teste via cURL

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/token   -H "Content-Type: application/json"   -d '{"sub":"everton.godoy@senac.com.br","scope":"consulta-videos"}' | jq -r '.token')

curl -X GET http://localhost:8081/api/secure-endpoint   -H "Authorization: Bearer $TOKEN"
```

---

## 🧠 Boas Práticas

- Não versionar `public.pem` com dados sensíveis.
- Atualizar chave pública quando o `token-senac` rotacionar chaves.
- Validar expiração e escopo antes de aceitar tokens.
- Utilizar HTTPS em ambientes produtivos.

---

## 📚 Versões e Dependências

| Componente | Versão |
|-------------|--------|
| Java | 17 |
| Spring Boot | 3.4.3 |
| JJWT | 0.12.6 |
| Maven | 3.9+ |

---

## ✅ Conclusão

O `token-senac-consumer` demonstra autenticação e autorização seguras entre microserviços usando JWT RS256, integrando-se perfeitamente com o `token-senac`.


## Explicações Adicionais
 - JwtValidatorService é um bean singleton e é dependência de inicialização da sua cadeia de segurança.
 - Em detalhes (fluxo do Spring ao subir a app):
   
 - 1 - Component scan / bean definitions
   * O Spring encontra suas classes anotadas (@Service, @Configuration, @Bean, etc.) e registra as definições de bean.
 - 2 - Criação de singletons “eager”
   * Por padrão, todos os singletons não @Lazy são instanciados durante o ApplicationContext#refresh(), antes de aceitar requisições.
 - 3 - SecurityFilterChain precisa estar pronta.
   * Nossa SecurityConfig expõe um @Bean SecurityFilterChain que adiciona o JwtAuthFilter:
     http.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
   - Para construir a SecurityFilterChain, o Spring precisa do bean JwtAuthFilter.
 - 4 - JwtAuthFilter depende do JwtValidatorService
   * O construtor do filtro recebe o JwtValidatorService (injeção por construtor).
   * Para criar o JwtAuthFilter, o Spring primeiro cria o JwtValidatorService.
   * → Resultado: o construtor do JwtValidatorService roda logo no boot (bem cedo), carregando a chave pública e validando config.

 - O contrutor de JwtValidatorService faz quatro coisas principais quando a aplicação sobe:
 - 1 - Injeta / Recebe as configurações do application.yml via @Value
   * issuer (quem emitiu o token e deve bater com o iss)
   * required-scope (escopo mínimo exigido)
   * accept-sub (opcional: restringir o sub)
   * clock-skew-seconds (tolerância de relógio)
   * public-key-path (onde está a chave pública no classpath)
 - 2 - Carrega a chave pública RSA (X.509) do PEM
   * Usa PemUtils.readPublicKeyFromPem(publicKeyPath) para:
     * a) ler o arquivo keys/public.pem do classpath,
     * b) remover os cabeçalhos/rodapés PEM,
     * c) decodificar Base64 → bytes DER,
     * d) criar um X509EncodedKeySpec,
     * e) montar um PublicKey com KeyFactory("RSA").
   - Faz cast para RSAPublicKey e guarda no campo publicKey.
 - 3 - Valida e fixa os parâmetros internos
   * Garante que issuer e requiredScope não são nulos/vazios.
   * Normaliza acceptSub (pode ser vazio).
   * Armazena clockSkewSeconds (será usado na checagem de exp/nbf). 
 - 4 - Prepara o serviço para verificação RS256 
   * Com a RSAPublicKey carregada, o serviço está pronto para:
     * verificar assinatura (RS256) dos JWTs,
     * checar issuer, expiração (com clock skew), not-before, subject (se configurado) e scope.

   Em resumo: o construtor injeta configs, carrega a chave pública e deixa tudo pronto para validar tokens. Se algo estiver errado (caminho do PEM, formato, configs), ele falha cedo na inicialização — o que é ótimo para não descobrir erro só na primeira requisição.

 - SecurityConfig
 - 1 - Leitura de configurações e descoberta de beans
   * O Spring varre o classpath, encontra @Configuration, @Component, @Service, etc., e registra definições de beans (não cria tudo ainda). 
 - 2 - Processa @Configuration (incluindo sua SecurityConfig)
   * SecurityConfig é usada para registrar os beans que ela declara (ex.: SecurityFilterChain, JwtAuthFilter).
   * A classe pode até ser instanciada/proxyficada cedo, mas os métodos @Bean só são executados quando o container precisa criar aqueles beans.
 - 3 - Criação dos singletons “eager”
   * Durante o ApplicationContext#refresh(), o Spring começa a instanciar os beans singletons conforme as dependências exigem.
 - 4 - Cadeia de segurança exige o JwtValidatorService
   * Para construir o bean SecurityFilterChain, o Spring precisa do bean JwtAuthFilter.
   * O JwtAuthFilter recebe no construtor o JwtValidatorService.
   * Logo, antes de concluir os beans de SecurityConfig, o Spring instancia o JwtValidatorService (para injetá-lo no filtro).
   * Resultado prático: você observa o construtor do JwtValidatorService rodando “antes” do bean SecurityFilterChain estar pronto — o que dá a impressão de que “SecurityConfig veio depois”.