# Castrapet — Campanha de Castração

Sistema web para a campanha de castração de cães e gatos do Serviço Social.

- **Tutores**: cadastro com senha, agendamento por data (com limite de vagas), histórico e cancelamento.
- **Veterinários**: painel com a fila de atendimento, início do atendimento e registro do procedimento (peso, anestesia, medicação, intercorrências, orientações de pós-operatório, apto/não apto).
- **Administradores**: indicadores da campanha e gestão de veterinários e administradores (criar, desativar, reativar).
- **Backend**: Spring Boot 3.5 (Java 21), Spring Security (sessão, CSRF, perfis), JPA + Flyway, PostgreSQL.
- **Frontend**: HTML/CSS/JS puro, servido pelo próprio Spring Boot (mesma origem, sem CORS).

## Estrutura

```
backend/        API Spring Boot (pom.xml, src/)
skeleton/       páginas HTML
styles/app.css  estilos compartilhados
brain/          JavaScript (app.js = utilitários compartilhados)
assets/         imagens
deploy/         nginx.conf (proxy TLS) e gitignore.template
Dockerfile      build da aplicação (imagens Red Hat UBI 9)
docker-compose.yml   app + PostgreSQL + nginx
```

O Maven copia `assets/`, `skeleton/`, `styles/` e `brain/` para dentro do JAR (`static/`), então o deploy é um único artefato.

## Antes do primeiro deploy

1. **`.gitignore`**: já está na raiz do projeto.
2. **Segredos**: `cp .env.example .env` e preencha:
   - `DB_PASSWORD`: `openssl rand -base64 24`
   - `CRYPTO_KEY`: `openssl rand -base64 32` (32 bytes em Base64). **Faça backup em cofre de segredos**: sem ela, CPF e telefone gravados ficam ilegíveis. Em produção, prefira injetar por Vault/IBM Key Protect/secrets do orquestrador em vez de `.env`.
   - `ADMIN_EMAIL` / `ADMIN_PASSWORD`: criam o primeiro administrador na primeira subida. Troque a senha depois e remova-a do `.env`.
3. **Certificado TLS**: coloque `fullchain.pem` e `privkey.pem` (certificado válido, p. ex. Let's Encrypt) em `./certs/`.
4. **Registro Red Hat**: `docker login registry.redhat.io` (ou `podman login`). As imagens usadas são `ubi9/openjdk-21`, `ubi9/openjdk-21-runtime`, `rhel9/postgresql-16` e `ubi9/nginx-124`. Fixe por digest e verifique as assinaturas antes de produção.

## Subir

```bash
docker compose up -d --build
```

A aplicação fica em `https://SEU_DOMINIO/`. O primeiro login de administrador usa o `ADMIN_EMAIL`/`ADMIN_PASSWORD` do `.env`, e a partir do painel é possível cadastrar os veterinários.

Verificação de saúde (interna): `/actuator/health/liveness` e `/actuator/health/readiness` (bloqueados no proxy público).

## Desenvolvimento local (sem Docker)

Requer Java 21, Maven 3.9+ e um PostgreSQL local. Para subir só o banco (as tabelas são criadas pelo Flyway na primeira execução):

```bash
export DB_PASSWORD=$(openssl rand -base64 18 | tr -d '/+=')
docker compose -f docker-compose.dev.yml up -d
```

Depois, no mesmo terminal:

```bash
export CRYPTO_KEY=$(openssl rand -base64 32)
export ADMIN_EMAIL=admin@exemplo.com ADMIN_PASSWORD='Troque123'
cd backend
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```

Acesse `http://127.0.0.1:8080/`. O perfil `dev` desativa apenas o cookie `Secure` (necessário em HTTP).

## Segurança implementada

- Senhas com **BCrypt** (custo 12); regra: 8–72 caracteres, com letra e número.
- Sessão em cookie `HttpOnly`, `SameSite=Strict`, `Secure`; timeout de 30 min; troca do ID de sessão no login; sessão revalidada a cada chamada (usuário desativado ou com perfil alterado é deslogado na hora).
- **CSRF** habilitado (token via `/api/auth/csrf` + cabeçalho).
- Autorização por perfil (`TUTOR`, `VETERINARIO`, `ADMIN`) no servidor; tutor acessa somente os próprios agendamentos.
- **CPF e telefone cifrados** em repouso (AES-256-GCM); CPF único via HMAC-SHA256.
- Bloqueio de força bruta no login (5 falhas/e-mail e 30/IP em 15 min) e `limit_req` no nginx. Mensagem de erro de login genérica.
- Validação no servidor (Bean Validation + CPF/telefone/senha) e no cliente; consultas parametrizadas (JPA).
- CSP restritiva (sem scripts/estilos inline), HSTS, `X-Frame-Options: DENY`, Referrer-Policy e Permissions-Policy; saída sempre via `textContent` (anti-XSS).
- Erros genéricos ao cliente, detalhes só no log; logs sem dados pessoais; logs em JSON no perfil `prod`.
- Containers sem root, `read_only`, `cap_drop: ALL`, `no-new-privileges`; banco em rede interna sem acesso externo; app escuta apenas no IP interno.
- Controle de concorrência: lock consultivo por data (vagas) e versionamento otimista (dois veterinários não iniciam o mesmo atendimento).

## Limitações / próximos passos

- O bloqueio de tentativas de login é em memória (por instância). Com várias réplicas, use armazenamento compartilhado (ex.: Redis).
- Autenticação **SAML/OIDC e MFA** (exigidos pela política de segurança corporativa para operações sensíveis) não foram implementados; hoje o login é por e-mail e senha. Recomenda-se integrar a um provedor de identidade antes de uso corporativo.
- Não há recuperação de senha por e-mail nem backups automatizados do banco: configure rotina de backup do volume `dados-db`.
- Adicione varredura de dependências (Mend) e SAST no CI.
- Nenhum teste foi executado: o projeto foi gerado sem rodar build, testes nem Docker nesta máquina, a pedido. Faça um primeiro `docker compose up --build` em ambiente de homologação e confira os logs.
