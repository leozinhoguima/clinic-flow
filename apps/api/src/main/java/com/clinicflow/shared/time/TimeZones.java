package com.clinicflow.shared.time;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Único ponto da API que converte entre horário LOCAL de uma unidade e instantes UTC.
 *
 * <p>Regra do projeto: no banco e nas regras de negócio só circulam {@link Instant}
 * (instante absoluto). O fuso ({@link ZoneId}) entra apenas para responder perguntas
 * como "que horas são em Manaus?" ou "quando começa o dia 08/12 em Belém?".
 */
public final class TimeZones {

    private TimeZones() {
    }

    /** Instante correspondente a uma data e hora locais da unidade. */
    public static Instant toInstant(LocalDate date, LocalTime time, ZoneId zone) {
        // atStartOfDay/ZonedDateTime.of tratam horário de verão: se a hora "não existe"
        // (pulo do relógio), o java.time avança para a próxima hora válida.
        return ZonedDateTime.of(date, time, zone).toInstant();
    }

    /** Data e hora locais (da unidade) de um instante. */
    public static LocalDateTime toLocal(Instant instant, ZoneId zone) {
        return LocalDateTime.ofInstant(instant, zone);
    }

    /** Data local (da unidade) de um instante. Ex.: 03:30Z de 09/12 é 08/12 em Manaus. */
    public static LocalDate toLocalDate(Instant instant, ZoneId zone) {
        return toLocal(instant, zone).toLocalDate();
    }

    /** "Hoje" no fuso da unidade, que pode ser diferente do "hoje" do servidor. */
    public static LocalDate today(Instant now, ZoneId zone) {
        return toLocalDate(now, zone);
    }

    /**
     * Intervalo [início, fim) de um dia LOCAL, em UTC. É assim que buscamos
     * "a agenda do dia" no banco: {@code starts_at >= inicio AND starts_at < fim}.
     */
    public static InstantRange dayRange(LocalDate date, ZoneId zone) {
        Instant start = date.atStartOfDay(zone).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(zone).toInstant();
        return new InstantRange(start, end);
    }

    /** Valida um identificador de fuso IANA (ex.: "America/Manaus"). */
    public static boolean isValidZone(String zoneId) {
        try {
            ZoneId.of(zoneId);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
