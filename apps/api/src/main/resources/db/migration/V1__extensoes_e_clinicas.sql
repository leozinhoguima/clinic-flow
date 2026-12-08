-- =============================================================================
-- V1: extensões e cadastros base de cada clínica (multiempresa)
-- =============================================================================
-- btree_gist permite usar "=" com tipos comuns (uuid) dentro de um índice GiST.
-- Precisamos disso na constraint de exclusão de conflitos de agenda (V3).
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- Clínica = "tenant". Tudo abaixo pertence a exatamente uma clínica.
CREATE TABLE clinics (
    id                      uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    name                    varchar(120) NOT NULL,
    slug                    varchar(60)  NOT NULL UNIQUE,
    -- Antecedência mínima para cancelar sem ser considerado "tardio".
    cancellation_min_hours  integer     NOT NULL DEFAULT 24 CHECK (cancellation_min_hours BETWEEN 0 AND 720),
    created_at              timestamptz NOT NULL DEFAULT now()
);

-- Unidade física da clínica. Cada uma tem o seu fuso horário (IANA, ex.: America/Manaus).
CREATE TABLE units (
    id          uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id   uuid         NOT NULL REFERENCES clinics (id),
    name        varchar(120) NOT NULL,
    city        varchar(80)  NOT NULL,
    state       varchar(2)   NOT NULL,
    timezone    varchar(60)  NOT NULL,
    -- Permite FKs compostas (clinic_id, id) nas tabelas filhas: o banco garante
    -- que um registro só aponte para uma unidade da MESMA clínica.
    UNIQUE (clinic_id, id),
    UNIQUE (clinic_id, name)
);

CREATE TABLE rooms (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id   uuid        NOT NULL,
    unit_id     uuid        NOT NULL,
    name        varchar(60) NOT NULL,
    FOREIGN KEY (clinic_id, unit_id) REFERENCES units (clinic_id, id),
    UNIQUE (clinic_id, id),
    UNIQUE (unit_id, id),
    UNIQUE (unit_id, name)
);

CREATE TABLE specialties (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id   uuid        NOT NULL REFERENCES clinics (id),
    name        varchar(80) NOT NULL,
    UNIQUE (clinic_id, id),
    UNIQUE (clinic_id, name)
);

-- Serviço/procedimento oferecido. Preço em centavos (inteiro) para evitar
-- erros de arredondamento de ponto flutuante.
CREATE TABLE services (
    id                uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id         uuid         NOT NULL,
    specialty_id      uuid         NOT NULL,
    name              varchar(120) NOT NULL,
    duration_minutes  integer      NOT NULL CHECK (duration_minutes BETWEEN 5 AND 480),
    price_cents       integer      NOT NULL CHECK (price_cents >= 0),
    active            boolean      NOT NULL DEFAULT true,
    FOREIGN KEY (clinic_id, specialty_id) REFERENCES specialties (clinic_id, id),
    UNIQUE (clinic_id, id),
    UNIQUE (clinic_id, name)
);

-- Convênios / operadoras aceitos pela clínica (fictícios).
CREATE TABLE insurance_plans (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id   uuid        NOT NULL REFERENCES clinics (id),
    name        varchar(80) NOT NULL,
    UNIQUE (clinic_id, id),
    UNIQUE (clinic_id, name)
);

CREATE TABLE professionals (
    id              uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id       uuid         NOT NULL,
    specialty_id    uuid         NOT NULL,
    name            varchar(120) NOT NULL,
    -- Conselho profissional (CRM, CRO, CREFITO...), número e UF.
    council         varchar(10)  NOT NULL DEFAULT 'CRM',
    council_number  varchar(20)  NOT NULL,
    council_state   varchar(2)   NOT NULL,
    active          boolean      NOT NULL DEFAULT true,
    FOREIGN KEY (clinic_id, specialty_id) REFERENCES specialties (clinic_id, id),
    UNIQUE (clinic_id, id),
    UNIQUE (clinic_id, council, council_number, council_state)
);

-- Quais serviços cada profissional realiza.
CREATE TABLE professional_services (
    clinic_id        uuid NOT NULL,
    professional_id  uuid NOT NULL,
    service_id       uuid NOT NULL,
    PRIMARY KEY (professional_id, service_id),
    FOREIGN KEY (clinic_id, professional_id) REFERENCES professionals (clinic_id, id),
    FOREIGN KEY (clinic_id, service_id)      REFERENCES services (clinic_id, id)
);

CREATE TABLE patients (
    id                       uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id                uuid         NOT NULL REFERENCES clinics (id),
    name                     varchar(120) NOT NULL,
    -- CPF só com dígitos. A API nunca devolve o valor completo (é mascarado).
    cpf                      varchar(11)  NOT NULL CHECK (cpf ~ '^[0-9]{11}$'),
    birth_date               date         NOT NULL,
    phone                    varchar(20),
    email                    varchar(120),
    insurance_plan_id        uuid,
    insurance_member_number  varchar(40),
    created_at               timestamptz  NOT NULL DEFAULT now(),
    FOREIGN KEY (clinic_id, insurance_plan_id) REFERENCES insurance_plans (clinic_id, id),
    UNIQUE (clinic_id, id),
    -- O mesmo CPF pode existir em clínicas diferentes, mas não duas vezes na mesma.
    UNIQUE (clinic_id, cpf)
);

CREATE INDEX idx_patients_clinic_name ON patients (clinic_id, lower(name));
