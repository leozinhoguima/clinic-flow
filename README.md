# ClinicFlow

Sistema web de agendamento de consultas e procedimentos para clínicas.
Front-end em Next.js e API em Java/Spring Boot.

> 🚧 Em construção. O README completo (problema, prints, arquitetura, modelo do banco e decisões técnicas) chega ao final do projeto.

## Estrutura

```
apps/
  api/   API REST: Java 21, Spring Boot 4, Spring Data JPA, Flyway, PostgreSQL
  web/   Interface: Next.js (App Router), React, TypeScript, Tailwind CSS
docs/    Referência visual e imagens do README
```

Os dois apps são independentes (a API usa Maven e o web usa npm), por isso não há npm workspaces.

## Como rodar localmente

### 1. PostgreSQL 16 ou mais recente

O projeto usa a extensão `btree_gist` e `gen_random_uuid()`, disponíveis no PostgreSQL 16+.
Se você não tiver um, suba um com Docker:

```bash
docker run -d --name postgres -p 5432:5432 -e POSTGRES_PASSWORD=postgres postgres:18
```

Crie o banco do projeto:

```bash
docker exec postgres createdb -U postgres clinicflow
```

### 2. API (porta 8080)

```bash
cd apps/api
cp application-example.yml application-local.yml   # preencha a senha do banco
./mvnw spring-boot:run                               # no Windows: mvnw.cmd spring-boot:run
```

Na subida, o Flyway aplica as migrations de `src/main/resources/db/migration`.
Swagger UI: http://localhost:8080/docs

### 3. Web (porta 3000)

```bash
cd apps/web
cp .env.example .env.local
npm install
npm run dev
```
