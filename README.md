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

Crie o banco do projeto e um usuário dedicado, dono só desse banco (a API não usa o superusuário):

```bash
docker exec postgres createdb -U postgres clinicflow
docker exec postgres psql -U postgres   -c "CREATE ROLE clinicflow LOGIN PASSWORD 'escolha-uma-senha'"   -c "ALTER DATABASE clinicflow OWNER TO clinicflow"
```

> A extensão `btree_gist` é "trusted": o dono do banco consegue criá-la pelas migrations sem ser superusuário, igual ao que acontece no Neon em produção.

### 2. API (porta 8080)

```bash
cd apps/api
cp application-example.yml application-local.yml   # preencha a senha do usuário clinicflow
./mvnw spring-boot:run -Dspring-boot.run.profiles=seed   # no Windows: mvnw.cmd ...
```

Na subida, o Flyway aplica as migrations de `src/main/resources/db/migration` e o perfil `seed`
**apaga e recria** os dados fictícios (2 clínicas, unidades em fusos diferentes, profissionais,
pacientes e agendamentos de ontem até daqui a 7 dias). Sem o perfil, a API sobe com os dados que já existem.

Testes: `./mvnw verify` (regras de negócio com JUnit/Mockito + um teste que sobe a aplicação contra o banco).
Swagger UI: http://localhost:8080/docs

### 3. Web (porta 3000)

```bash
cd apps/web
cp .env.example .env.local
npm install
npm run dev
```
