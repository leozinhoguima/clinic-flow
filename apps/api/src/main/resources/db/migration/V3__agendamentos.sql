-- =============================================================================
-- V3: agendamentos, histórico de status e as constraints anti-conflito
-- =============================================================================

CREATE TABLE appointments (
    id                   uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id            uuid         NOT NULL,
    unit_id              uuid         NOT NULL,
    professional_id      uuid         NOT NULL,
    -- Telemedicina não ocupa sala: room_id pode ser nulo.
    room_id              uuid,
    patient_id           uuid         NOT NULL,
    service_id           uuid         NOT NULL,
    insurance_plan_id    uuid,
    type                 varchar(20)  NOT NULL CHECK (type IN ('PRESENCIAL', 'TELEMEDICINA', 'RETORNO')),
    status               varchar(20)  NOT NULL CHECK (status IN (
                             'AGENDADO', 'CONFIRMADO', 'EM_ATENDIMENTO', 'CONCLUIDO',
                             'CANCELADO', 'NAO_COMPARECEU', 'REAGENDADO')),
    -- Sempre em UTC (timestamptz guarda o instante absoluto).
    starts_at            timestamptz  NOT NULL,
    ends_at              timestamptz  NOT NULL,
    notes                varchar(1000),
    send_reminder        boolean      NOT NULL DEFAULT false,
    -- Rastro do reagendamento: o novo agendamento aponta para o original.
    rescheduled_from_id  uuid,
    cancellation_reason  varchar(500),
    cancelled_at         timestamptz,
    late_cancellation    boolean      NOT NULL DEFAULT false,
    created_at           timestamptz  NOT NULL DEFAULT now(),
    updated_at           timestamptz  NOT NULL DEFAULT now(),
    -- Controle de concorrência otimista (@Version no JPA).
    version              bigint       NOT NULL DEFAULT 0,

    -- FKs compostas: tudo precisa pertencer à MESMA clínica do agendamento.
    FOREIGN KEY (clinic_id, unit_id)             REFERENCES units (clinic_id, id),
    FOREIGN KEY (unit_id, room_id)               REFERENCES rooms (unit_id, id),
    FOREIGN KEY (clinic_id, professional_id)     REFERENCES professionals (clinic_id, id),
    FOREIGN KEY (clinic_id, patient_id)          REFERENCES patients (clinic_id, id),
    FOREIGN KEY (clinic_id, service_id)          REFERENCES services (clinic_id, id),
    FOREIGN KEY (clinic_id, insurance_plan_id)   REFERENCES insurance_plans (clinic_id, id),
    FOREIGN KEY (clinic_id, rescheduled_from_id) REFERENCES appointments (clinic_id, id),
    UNIQUE (clinic_id, id),

    CHECK (starts_at < ends_at),
    CHECK (status <> 'CANCELADO' OR (cancellation_reason IS NOT NULL AND length(trim(cancellation_reason)) > 0)),
    CHECK (type <> 'TELEMEDICINA' OR room_id IS NULL),

    -- -------------------------------------------------------------------------
    -- Conflitos de agenda garantidos pelo banco.
    -- tstzrange(inicio, fim, '[)') = intervalo fechado no início e aberto no fim,
    -- então 09:00-09:30 e 09:30-10:00 NÃO se sobrepõem.
    -- "&&" = "os intervalos se sobrepõem". Só valem para status que ocupam o
    -- horário: um agendamento cancelado/reagendado libera o horário.
    -- Mesmo com duas requisições simultâneas, só uma consegue gravar.
    -- -------------------------------------------------------------------------
    CONSTRAINT ex_appointments_professional_overlap EXCLUDE USING gist (
        professional_id WITH =,
        tstzrange(starts_at, ends_at, '[)') WITH &&
    ) WHERE (status IN ('AGENDADO', 'CONFIRMADO', 'EM_ATENDIMENTO', 'CONCLUIDO')),

    CONSTRAINT ex_appointments_room_overlap EXCLUDE USING gist (
        room_id WITH =,
        tstzrange(starts_at, ends_at, '[)') WITH &&
    ) WHERE (room_id IS NOT NULL AND status IN ('AGENDADO', 'CONFIRMADO', 'EM_ATENDIMENTO', 'CONCLUIDO'))
);

CREATE INDEX idx_appointments_unit_day ON appointments (clinic_id, unit_id, starts_at);
CREATE INDEX idx_appointments_patient ON appointments (clinic_id, patient_id, starts_at);
CREATE INDEX idx_appointments_rescheduled_from ON appointments (rescheduled_from_id);

-- Auditoria: cada mudança de status vira uma linha aqui (só inserimos, nunca alteramos).
CREATE TABLE appointment_status_history (
    id              uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id       uuid         NOT NULL,
    appointment_id  uuid         NOT NULL,
    -- Nulo na criação do agendamento.
    from_status     varchar(20),
    to_status       varchar(20)  NOT NULL,
    changed_by      varchar(120) NOT NULL,
    changed_at      timestamptz  NOT NULL DEFAULT now(),
    reason          varchar(500),
    FOREIGN KEY (clinic_id, appointment_id) REFERENCES appointments (clinic_id, id) ON DELETE CASCADE
);

CREATE INDEX idx_status_history_appointment ON appointment_status_history (appointment_id, changed_at);
CREATE INDEX idx_status_history_clinic_recent ON appointment_status_history (clinic_id, changed_at DESC);
