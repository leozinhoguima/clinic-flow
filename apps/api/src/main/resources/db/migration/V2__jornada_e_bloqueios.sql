-- =============================================================================
-- V2: jornada semanal dos profissionais e bloqueios (férias, folgas)
-- =============================================================================

-- Jornada semanal. Os horários são LOCAIS da unidade (time sem fuso):
-- "segunda das 08:00 às 18:00 em Manaus" continua valendo mesmo se a regra de
-- fuso mudar. A conversão para UTC acontece na hora de calcular os horários.
-- day_of_week segue a ISO-8601 (1 = segunda ... 7 = domingo), igual ao
-- java.time.DayOfWeek.
CREATE TABLE work_schedules (
    id               uuid    PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id        uuid    NOT NULL,
    professional_id  uuid    NOT NULL,
    unit_id          uuid    NOT NULL,
    room_id          uuid,
    day_of_week      integer NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_time       time    NOT NULL,
    end_time         time    NOT NULL,
    break_start      time,
    break_end        time,
    FOREIGN KEY (clinic_id, professional_id) REFERENCES professionals (clinic_id, id),
    FOREIGN KEY (clinic_id, unit_id)         REFERENCES units (clinic_id, id),
    -- A sala precisa ser da mesma unidade da jornada.
    FOREIGN KEY (unit_id, room_id)           REFERENCES rooms (unit_id, id),
    CHECK (start_time < end_time),
    -- Intervalo é opcional, mas se existir precisa estar dentro da jornada.
    CHECK (
        (break_start IS NULL AND break_end IS NULL)
        OR (break_start IS NOT NULL AND break_end IS NOT NULL
            AND start_time <= break_start AND break_start < break_end AND break_end <= end_time)
    ),
    UNIQUE (clinic_id, id)
);

CREATE INDEX idx_work_schedules_professional ON work_schedules (professional_id, day_of_week);
CREATE INDEX idx_work_schedules_unit ON work_schedules (clinic_id, unit_id, day_of_week);

-- Bloqueios pontuais na agenda (férias, folga, congresso). Instantes absolutos em UTC.
CREATE TABLE schedule_blocks (
    id               uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    clinic_id        uuid         NOT NULL,
    professional_id  uuid         NOT NULL,
    starts_at        timestamptz  NOT NULL,
    ends_at          timestamptz  NOT NULL,
    reason           varchar(120) NOT NULL,
    FOREIGN KEY (clinic_id, professional_id) REFERENCES professionals (clinic_id, id),
    CHECK (starts_at < ends_at),
    UNIQUE (clinic_id, id)
);

CREATE INDEX idx_schedule_blocks_professional ON schedule_blocks USING gist (professional_id, tstzrange(starts_at, ends_at, '[)'));
