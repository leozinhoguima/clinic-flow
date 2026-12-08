# ClinicFlow

Sistema web de agendamento de consultas e procedimentos para clínicas, com **front-end em Next.js** e **API em Java/Spring Boot**.

[![CI](https://github.com/leozinhoguima/clinic-flow/actions/workflows/ci.yml/badge.svg)](https://github.com/leozinhoguima/clinic-flow/actions/workflows/ci.yml)

- **Demo:** https://clinic-flow-leonardo-carrera-guimaraes-projects.vercel.app
- **Swagger da API:** https://clinicflow-api-7q76.onrender.com/docs

> A API fica no plano gratuito do Render e "dorme" sem acessos: o primeiro carregamento pode levar perto de um minuto, com a tela "Acordando o servidor…".

> Ambiente de demonstração, sem login e com dados fictícios. As clínicas "Clínica Vida Plena" e "Centro Médico Aurora" não existem. Os dados são recriados todo dia.

![Agenda do dia por profissional](docs/screenshots/agenda.jpg)

## O problema

Uma recepção de clínica precisa responder rápido a perguntas como "o Dr. Ricardo tem horário amanhã para um eletrocardiograma?". Planilhas e agendas de papel não protegem contra os erros mais caros:

- **Dois pacientes no mesmo horário** com o mesmo médico ou na mesma sala, principalmente quando duas recepcionistas agendam ao mesmo tempo.
- **Horário errado por causa de fuso.** Uma rede com unidades em São Paulo, Manaus e Belém mostra 15h para uma consulta que, na unidade, é às 14h.
- **Agendar fora da jornada**, no intervalo, nas férias do médico ou no passado.
- **Perder o rastro.** Quem cancelou, quando, por quê, e se foi em cima da hora.

O ClinicFlow resolve isso com regras de negócio na API e no banco: a agenda mostra os horários livres calculados a partir da jornada de cada profissional, e o próprio PostgreSQL recusa sobreposições.

## Funcionalidades

- **Agenda do dia por unidade**, com um card por profissional (especialidade, CRM, sala, serviços com preço e duração) e a grade de horários colorida por status. Navegação por Ontem / Hoje / Amanhã e filtros por especialidade e tipo (presencial, telemedicina, retorno).
- **Novo agendamento**: horários livres calculados pela API para o serviço escolhido, busca de paciente, convênio, observações e lembrete.
- **Ciclo de vida da consulta**: confirmar, iniciar, concluir, registrar falta, cancelar (com motivo e aviso de cancelamento tardio) e reagendar, com histórico de cada mudança.
- **Pacientes** com busca por nome ou parte do CPF e cadastro com validação dos dígitos verificadores. O CPF aparece sempre mascarado (`***.492.108-**`).
- **Multiempresa**: cada clínica tem unidades, profissionais, serviços e pacientes próprios, sem vazamento entre elas.
- **Fusos horários**: cada unidade mostra a agenda no próprio fuso, com aviso quando o fuso do navegador é outro.

| Novo agendamento | Detalhes e histórico |
| --- | --- |
| ![Painel de novo agendamento](docs/screenshots/novo-agendamento.jpg) | ![Detalhes do agendamento](docs/screenshots/detalhes-agendamento.jpg) |

![Pacientes com CPF mascarado](docs/screenshots/pacientes.jpg)

## Arquitetura

```mermaid
flowchart LR
    U[Navegador] -->|HTTPS| W["Web<br/>Next.js + React + Tailwind<br/>(Vercel)"]
    W -->|"REST/JSON<br/>cabeçalho X-Clinic-Id"| A["API<br/>Java 21 + Spring Boot 4<br/>(Render, Docker)"]
    A -->|"JDBC (Hibernate + Flyway)"| D[("PostgreSQL<br/>(Neon)")]
```

```
apps/
  api/   API REST: Java 21, Spring Boot 4, Spring Data JPA (Hibernate), Flyway, PostgreSQL
  web/   Interface: Next.js 16 (App Router), React 19, TypeScript strict, Tailwind CSS 4
docs/    Referência visual e prints
```

Os dois apps são independentes (a API usa Maven e o web usa npm), por isso não há npm workspaces. **Todas as regras de negócio ficam na API**; o web só exibe e envia dados.

### Organização da API

A API é organizada por funcionalidade (`appointment/`, `scheduling/`, `patient/`, `professional/`…), como os módulos do NestJS. Dentro de cada pacote, as camadas são separadas:

```
controller  →  service  →  repository  →  banco
 (HTTP, DTOs)   (regras)    (Spring Data JPA)
```

- **DTOs são `record`s** do Java com Bean Validation (`@NotNull`, `@Size`, `@ValidCpf`…). As entidades JPA nunca saem da API.
- **Regras puras em classes isoladas**, sem Spring nem banco: `AppointmentStatus` (máquina de estados), `CancellationPolicy` (prazo de cancelamento) e `AvailabilityCalculator` (horários livres). Elas recebem o "agora" como parâmetro (ou via `Clock` injetado), então os testes são determinísticos.
- **Erros**: um `@RestControllerAdvice` converte exceções em `ProblemDetail` (RFC 9457) com mensagens em português. 400 para validação, 404 para dado inexistente (ou de outra clínica), 409 para conflito de horário e 422 para regra de negócio.

## Modelo do banco

```mermaid
erDiagram
    clinics ||--o{ units : possui
    clinics ||--o{ specialties : possui
    clinics ||--o{ insurance_plans : possui
    clinics ||--o{ patients : possui
    units ||--o{ rooms : possui
    specialties ||--o{ services : agrupa
    specialties ||--o{ professionals : agrupa
    professionals ||--o{ professional_services : oferece
    services ||--o{ professional_services : "é oferecido em"
    professionals ||--o{ work_schedules : "tem jornada"
    units ||--o{ work_schedules : "acontece em"
    rooms |o--o{ work_schedules : usa
    professionals ||--o{ schedule_blocks : "tem bloqueios"
    insurance_plans |o--o{ patients : cobre
    patients ||--o{ appointments : marca
    professionals ||--o{ appointments : atende
    services ||--o{ appointments : "é de"
    units ||--o{ appointments : "acontece em"
    rooms |o--o{ appointments : ocupa
    appointments |o--o| appointments : "reagendado de"
    appointments ||--o{ appointment_status_history : registra

    clinics {
        uuid id PK
        varchar name
        varchar slug
        int cancellation_min_hours
        timestamptz created_at
    }
    units {
        uuid id PK
        uuid clinic_id FK
        varchar name
        varchar timezone "ex.: America/Manaus"
    }
    professionals {
        uuid id PK
        uuid clinic_id FK
        uuid specialty_id FK
        varchar name
        varchar council "CRM"
        varchar council_number
        varchar council_state
    }
    services {
        uuid id PK
        uuid clinic_id FK
        uuid specialty_id FK
        varchar name
        int duration_minutes
        int price_cents
    }
    patients {
        uuid id PK
        uuid clinic_id FK
        varchar name
        varchar cpf "11 dígitos, único por clínica"
        date birth_date
        uuid insurance_plan_id FK
    }
    work_schedules {
        uuid id PK
        uuid professional_id FK
        uuid unit_id FK
        uuid room_id FK
        int day_of_week "1 = segunda"
        time start_time "hora local da unidade"
        time end_time
        time break_start
        time break_end
    }
    schedule_blocks {
        uuid id PK
        uuid professional_id FK
        timestamptz starts_at
        timestamptz ends_at
        varchar reason "férias, folga..."
    }
    appointments {
        uuid id PK
        uuid clinic_id FK
        uuid unit_id FK
        uuid professional_id FK
        uuid room_id FK "nulo na telemedicina"
        uuid patient_id FK
        uuid service_id FK
        varchar type
        varchar status
        timestamptz starts_at "UTC"
        timestamptz ends_at "UTC"
        uuid rescheduled_from_id FK
        varchar cancellation_reason
        boolean late_cancellation
        bigint version "lock otimista"
    }
    appointment_status_history {
        uuid id PK
        uuid appointment_id FK
        varchar from_status
        varchar to_status
        varchar changed_by
        timestamptz changed_at
        varchar reason
    }
```

Todas as tabelas (menos `clinics`) têm `clinic_id`. As tabelas de catálogo (rooms, specialties, services, insurance_plans) foram resumidas no diagrama.

## Regras de negócio

### Máquina de estados

```mermaid
stateDiagram-v2
    [*] --> AGENDADO
    AGENDADO --> CONFIRMADO
    AGENDADO --> EM_ATENDIMENTO
    CONFIRMADO --> EM_ATENDIMENTO
    EM_ATENDIMENTO --> CONCLUIDO
    AGENDADO --> CANCELADO
    CONFIRMADO --> CANCELADO
    AGENDADO --> NAO_COMPARECEU
    CONFIRMADO --> NAO_COMPARECEU
    AGENDADO --> REAGENDADO
    CONFIRMADO --> REAGENDADO
    CONCLUIDO --> [*]
    CANCELADO --> [*]
    NAO_COMPARECEU --> [*]
    REAGENDADO --> [*]
```

- O status é um `enum` em Java com as transições permitidas. A entidade `Appointment` **não tem `setStatus`**: o status só muda por métodos como `confirm()` e `cancel(motivo)`, que consultam a máquina de estados. Uma transição inválida (cancelar uma consulta concluída, por exemplo) responde **422**.
- Toda mudança grava uma linha em `appointment_status_history`: status anterior, novo status, quem mudou, quando e por quê.
- **Reagendamento** marca o original como `REAGENDADO` e cria um novo agendamento com `rescheduled_from_id` apontando para ele, tudo numa transação só.
- **Cancelamento** exige motivo. Cada clínica configura a antecedência mínima (ex.: 24h); abaixo dela, o cancelamento é aceito mas fica marcado como **tardio**.

### Disponibilidade

Os horários livres são calculados (`AvailabilityCalculator`) a partir de:

1. a **jornada semanal** do profissional na unidade (em horário local), menos o **intervalo**;
2. os **bloqueios** (férias, folgas);
3. os **agendamentos** que ocupam horário;
4. a **duração do serviço** escolhido.

Também são recusados agendamentos **no passado** e **fora da jornada**.

## Decisões técnicas

### Datas sempre em UTC, exibição no fuso da unidade

- O banco guarda `timestamptz` e o Java usa `Instant`. Não existe "horário sem fuso" para um agendamento.
- Cada unidade tem seu fuso (`America/Sao_Paulo`, `America/Manaus`, `America/Belem`). A tela mostra **sempre o horário local da unidade**, nunca o do navegador.
- A jornada (`time`) é hora "de parede" da unidade e só vira instante quando combinada com uma data e o fuso.
- As conversões ficam centralizadas num único lugar em cada app: `TimeZones` na API e `src/lib/datetime.ts` no web (com `date-fns` + `@date-fns/tz`).
- **Virada de dia**: uma consulta às 23:30 em Manaus é 03:30 UTC do dia seguinte. A API decide "de que dia é" pelo fuso da unidade, e o web mostra "no seu fuso: 00:30 (dia seguinte)" para quem está em São Paulo.

### Conflitos garantidos pelo banco

A API verifica sobreposição antes de salvar, para devolver uma mensagem amigável. Mas duas requisições simultâneas podem passar juntas por essa verificação. Por isso a garantia final é uma **constraint de exclusão** do PostgreSQL, criada por migration do Flyway com a extensão `btree_gist`:

```sql
CONSTRAINT ex_appointments_professional_overlap EXCLUDE USING gist (
    professional_id WITH =,
    tstzrange(starts_at, ends_at, '[)') WITH &&
) WHERE (status IN ('AGENDADO', 'CONFIRMADO', 'EM_ATENDIMENTO', 'CONCLUIDO'))
```

"Mesmo profissional **e** intervalos que se sobrepõem (`&&`)" é proibido. O intervalo `[)` permite consultas coladas (uma termina às 10:00 e a outra começa às 10:00), e o `WHERE` faz um horário cancelado voltar a ficar livre. Existe uma constraint igual para a **sala**. Quando o banco recusa, o `@RestControllerAdvice` traduz o erro para **409** com mensagem clara. Num teste com 6 requisições simultâneas para o mesmo horário, 1 foi criada e 5 receberam 409.

### Multiempresa sem vazamento entre clínicas

Garantido em três camadas:

1. **Cabeçalho obrigatório**: um interceptor (equivalente a um Guard do NestJS) exige `X-Clinic-Id` em toda rota `/api/**` e confere se a clínica existe.
2. **Toda consulta filtra por `clinic_id`**: os repositories só têm métodos como `findByIdAndClinicId`. Um id de outra clínica simplesmente "não existe" e responde **404** (e não 403, para não revelar que o registro existe).
3. **Chaves estrangeiras compostas** no banco: por exemplo, `FOREIGN KEY (clinic_id, professional_id) REFERENCES professionals (clinic_id, id)`. Mesmo com um bug na API, o banco recusa um agendamento da clínica A apontando para um profissional da clínica B.

### Sem login, de propósito

Para quem abre o link cair direto na agenda, o projeto não tem autenticação:

- um **seletor de clínica** no topo define o `X-Clinic-Id`;
- as mudanças de status são registradas em nome de uma usuária fixa de demonstração, **"Dra. Helena Silveira · Diretoria Clínica"**;
- uma faixa avisa: "Ambiente de demonstração · dados fictícios".

O modelo já está pronto para **Spring Security + JWT**: bastaria tirar o `clinicId` e o usuário do token, em vez do cabeçalho e do usuário fixo. Os services já recebem os dois como parâmetro.

### Schema só por migrations (Flyway)

O schema é criado e versionado apenas pelo Flyway (`src/main/resources/db/migration`), em SQL puro. O Hibernate roda com `ddl-auto=validate`: ele **não altera** o banco, só confere na subida se as entidades batem com as tabelas (se não baterem, a API não sobe).

### Java e Spring Boot no back-end

- **Tipagem forte** em toda a regra de negócio, com `record`s e `enum`s.
- **Spring Data JPA** reduz o código de acesso a dados, e **queries nativas** são usadas onde SQL deixa mais claro (sobreposição com `tstzrange`).
- **Transações declarativas** (`@Transactional`): no reagendamento, se o novo horário der conflito, o original continua intacto.
- **Lock otimista** (`@Version`): duas pessoas alterando a mesma consulta ao mesmo tempo resultam em 409 para a segunda, em vez de uma sobrescrever a outra.

## Como rodar localmente

### 1. PostgreSQL 16 ou mais recente

O projeto usa a extensão `btree_gist` e `gen_random_uuid()`. Se você não tiver um PostgreSQL, suba um com Docker:

```bash
docker run -d --name postgres -p 5432:5432 -e POSTGRES_PASSWORD=postgres postgres:18
```

Crie o banco do projeto e um usuário dedicado, dono só desse banco (a API não usa o superusuário):

```bash
docker exec postgres createdb -U postgres clinicflow
docker exec postgres psql -U postgres -c "CREATE ROLE clinicflow LOGIN PASSWORD 'escolha-uma-senha'" -c "ALTER DATABASE clinicflow OWNER TO clinicflow"
```

> A extensão `btree_gist` é "trusted": o dono do banco consegue criá-la pelas migrations sem ser superusuário, como acontece no Neon em produção.

### 2. API (porta 8080)

Requisitos: Java 21 ou mais recente. O Maven vem junto (Maven Wrapper).

```bash
cd apps/api
cp application-example.yml application-local.yml   # preencha a senha do usuário clinicflow
./mvnw spring-boot:run -Dspring-boot.run.profiles=seed   # no Windows: mvnw.cmd ...
```

Na subida, o Flyway aplica as migrations e o perfil `seed` **apaga e recria** os dados fictícios: 2 clínicas, 4 unidades em 3 fusos diferentes, profissionais, pacientes e agendamentos de ontem até daqui a 7 dias, sempre relativos à data atual. Sem o perfil, a API sobe com os dados que já existem.

- Swagger UI: http://localhost:8080/docs
- Testes: `./mvnw verify` (regras de negócio com JUnit e Mockito, mais um teste que sobe a aplicação contra o banco)

### 3. Web (porta 3000)

Requisitos: Node.js 24.

```bash
cd apps/web
cp .env.example .env.local
npm install
npm run dev
```

Abra http://localhost:3000.

## Deploy

| Parte | Onde | Como |
| --- | --- | --- |
| Banco | Neon (PostgreSQL gerenciado) | as migrations rodam na subida da API |
| API | Render (plano gratuito, Docker) | `render.yaml` na raiz (Blueprint) + `apps/api/Dockerfile` |
| Web | Vercel | Root Directory `apps/web`, variável `NEXT_PUBLIC_API_URL` |

- **CI** (`.github/workflows/ci.yml`): a cada push roda `mvn verify` contra um PostgreSQL 18 de verdade, e lint, checagem de tipos e build no web. O Render só publica depois que o CI passa.
- **Servidor dormindo**: no plano gratuito, a API dorme sem acessos e leva perto de um minuto para acordar. O web mostra "Acordando o servidor…" e tenta de novo sozinho, em vez de exibir erro.
- **Reset diário da demo**: com `DEMO_DAILY_RESET=true`, a API recria os dados fictícios quando percebe que eles são de um dia anterior, na subida e a cada 30 minutos. Um cron às 4h não funcionaria, porque o servidor estaria dormindo. Isso também popula o banco vazio no primeiro deploy.
- **Variáveis da API**: `DATABASE_URL` (`jdbc:postgresql://<host-do-neon>/<banco>?sslmode=require`), `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `CORS_ALLOWED_ORIGINS` (aceita curingas, como `https://clinic-flow-*.vercel.app` para os previews) e `DEMO_DAILY_RESET`.
- **Health check**: `/actuator/health/liveness`, que não consulta o banco, para a checagem do Render não manter o Neon acordado à toa.
