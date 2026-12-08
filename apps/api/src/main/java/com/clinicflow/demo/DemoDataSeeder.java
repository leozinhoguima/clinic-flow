package com.clinicflow.demo;

import com.clinicflow.appointment.Appointment;
import com.clinicflow.appointment.Appointment.StatusChange;
import com.clinicflow.appointment.AppointmentRepository;
import com.clinicflow.appointment.AppointmentStatus;
import com.clinicflow.appointment.AppointmentStatusHistory;
import com.clinicflow.appointment.AppointmentStatusHistoryRepository;
import com.clinicflow.appointment.AppointmentType;
import com.clinicflow.appointment.CancellationPolicy;
import com.clinicflow.catalog.InsurancePlan;
import com.clinicflow.catalog.InsurancePlanRepository;
import com.clinicflow.catalog.MedicalService;
import com.clinicflow.catalog.MedicalServiceRepository;
import com.clinicflow.catalog.Specialty;
import com.clinicflow.catalog.SpecialtyRepository;
import com.clinicflow.clinic.Clinic;
import com.clinicflow.clinic.ClinicRepository;
import com.clinicflow.clinic.Room;
import com.clinicflow.clinic.RoomRepository;
import com.clinicflow.clinic.Unit;
import com.clinicflow.clinic.UnitRepository;
import com.clinicflow.patient.Patient;
import com.clinicflow.patient.PatientRepository;
import com.clinicflow.professional.Professional;
import com.clinicflow.professional.ProfessionalRepository;
import com.clinicflow.professional.ProfessionalServiceLink;
import com.clinicflow.professional.ProfessionalServiceLinkRepository;
import com.clinicflow.professional.ScheduleBlock;
import com.clinicflow.professional.ScheduleBlockRepository;
import com.clinicflow.professional.WorkSchedule;
import com.clinicflow.professional.WorkScheduleRepository;
import com.clinicflow.scheduling.AvailabilityCalculator;
import com.clinicflow.scheduling.DayShift;
import com.clinicflow.shared.config.ClinicflowProperties;
import com.clinicflow.shared.cpf.Cpf;
import com.clinicflow.shared.time.InstantRange;
import com.clinicflow.shared.time.TimeZones;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SATURDAY;
import static java.time.DayOfWeek.SUNDAY;
import static java.time.DayOfWeek.THURSDAY;
import static java.time.DayOfWeek.TUESDAY;
import static java.time.DayOfWeek.WEDNESDAY;

/**
 * Gera os dados fictícios de demonstração, com datas RELATIVAS a hoje: de ontem
 * até 7 dias à frente, para a demo sempre abrir com a agenda preenchida.
 *
 * <p>O gerador respeita as mesmas regras do sistema (jornada, intervalo,
 * bloqueios, sem sobreposição) e usa um Random com semente fixa. Os status
 * dependem do horário: o que já passou vira CONCLUIDO/NAO_COMPARECEU, o que está
 * acontecendo vira EM_ATENDIMENTO e o futuro fica AGENDADO/CONFIRMADO, sempre
 * passando pelas transições da máquina de estados e gerando histórico.
 */
@Component
public class DemoDataSeeder {

    /** Ids fixos: o front pode guardar a clínica escolhida e ela continua válida após o reset. */
    public static final UUID VIDA_PLENA_ID = UUID.fromString("0f1e2d3c-4b5a-4697-8a1b-000000000001");
    public static final UUID AURORA_ID = UUID.fromString("0f1e2d3c-4b5a-4697-8a1b-000000000002");

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final Set<DayOfWeek> WEEKDAYS = EnumSet.of(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY);
    private static final Set<DayOfWeek> EVERY_DAY = EnumSet.allOf(DayOfWeek.class);

    private static final String[] FIRST_NAMES = {"Ana", "Bruno", "Carla", "Daniel", "Eduarda", "Fábio", "Gabriela",
            "Heitor", "Isabela", "João", "Karina", "Lucas", "Mariana", "Nicolas", "Olívia", "Pedro", "Raquel",
            "Samuel", "Tânia", "Vítor", "Yasmin", "Otávio", "Letícia", "Rafael", "Beatriz", "Caio", "Débora", "Elias"};
    private static final String[] LAST_NAMES = {"Almeida", "Barros", "Cardoso", "Dias", "Esteves", "Fonseca", "Gomes",
            "Lacerda", "Macedo", "Nunes", "Oliveira", "Pacheco", "Queiroz", "Rezende", "Siqueira", "Teixeira",
            "Valente", "Xavier", "Moura", "Bastos", "Coutinho", "Prates"};
    private static final String[] NOTES = {"Check-up anual de rotina.", "Paciente relata dor ao subir escadas.",
            "Renovação de receita de uso contínuo.", "Retorno com exames laboratoriais.",
            "Primeira consulta; trazer exames anteriores.", "Acompanhamento pós-tratamento."};
    private static final String[] CANCEL_REASONS = {"Paciente pediu para remarcar por viagem.",
            "Conflito com o horário de trabalho do paciente.", "Paciente com sintomas gripais.",
            "Paciente resolveu a queixa e não precisa mais da consulta."};

    private final JdbcTemplate jdbc;
    private final ClinicRepository clinics;
    private final UnitRepository units;
    private final RoomRepository rooms;
    private final SpecialtyRepository specialties;
    private final MedicalServiceRepository services;
    private final InsurancePlanRepository insurancePlans;
    private final ProfessionalRepository professionals;
    private final ProfessionalServiceLinkRepository links;
    private final WorkScheduleRepository schedules;
    private final ScheduleBlockRepository blocks;
    private final PatientRepository patients;
    private final AppointmentRepository appointments;
    private final AppointmentStatusHistoryRepository history;
    private final Clock clock;
    private final String demoUser;

    public DemoDataSeeder(JdbcTemplate jdbc, ClinicRepository clinics, UnitRepository units, RoomRepository rooms,
                          SpecialtyRepository specialties, MedicalServiceRepository services,
                          InsurancePlanRepository insurancePlans, ProfessionalRepository professionals,
                          ProfessionalServiceLinkRepository links, WorkScheduleRepository schedules,
                          ScheduleBlockRepository blocks, PatientRepository patients,
                          AppointmentRepository appointments, AppointmentStatusHistoryRepository history,
                          Clock clock, ClinicflowProperties properties) {
        this.jdbc = jdbc;
        this.clinics = clinics;
        this.units = units;
        this.rooms = rooms;
        this.specialties = specialties;
        this.services = services;
        this.insurancePlans = insurancePlans;
        this.professionals = professionals;
        this.links = links;
        this.schedules = schedules;
        this.blocks = blocks;
        this.patients = patients;
        this.appointments = appointments;
        this.history = history;
        this.clock = clock;
        this.demoUser = properties.demo().displayName();
    }

    /** Apaga TUDO e recria os dados de demonstração. Usado pelo perfil seed e pelo reset diário. */
    @Transactional
    public void reset() {
        long startedAt = System.currentTimeMillis();
        jdbc.execute("""
                TRUNCATE TABLE appointment_status_history, appointments, schedule_blocks, work_schedules,
                  professional_services, patients, professionals, services, specialties, insurance_plans,
                  rooms, units, clinics
                """);
        Instant now = clock.instant();
        Random random = new Random(42);
        seedVidaPlena(new Builder(now, random));
        seedAurora(new Builder(now, random));
        appointments.flush();
        log.info("Dados de demonstração recriados em {} ms: {} agendamentos, {} pacientes.",
                System.currentTimeMillis() - startedAt, appointments.count(), patients.count());
    }

    // ===================================================================== clínicas

    private void seedVidaPlena(Builder b) {
        b.clinic(VIDA_PLENA_ID, "Clínica Vida Plena", "vida-plena", 24);
        Unit jardins = b.unit("Unidade Jardins", "São Paulo", "SP", "America/Sao_Paulo");
        Unit umarizal = b.unit("Unidade Umarizal", "Belém", "PA", "America/Belem");
        b.rooms(jardins, "Consultório 01", "Consultório 02", "Consultório 03", "Consultório 04", "Sala de Procedimentos");
        b.rooms(umarizal, "Consultório 01", "Consultório 02");

        b.service("Cardiologia", "Consulta Cardiológica", 45, 38000);
        b.service("Cardiologia", "Eletrocardiograma (ECG)", 20, 15000);
        b.service("Cardiologia", "Check-up Cardiovascular", 60, 52000);
        b.service("Dermatologia", "Consulta Dermatológica", 30, 42000);
        b.service("Dermatologia", "Mapeamento de Pintas", 30, 35000);
        b.service("Dermatologia", "Procedimento Laser CO2", 60, 65000);
        b.service("Ortopedia", "Consulta Ortopédica", 40, 36000);
        b.service("Ortopedia", "Infiltração Articular", 30, 48000);
        b.service("Ortopedia", "Retorno Pós-Cirúrgico", 20, 0);
        b.service("Pediatria", "Puericultura e Crescimento", 50, 36000);
        b.service("Pediatria", "Consulta de Urgência Pediátrica", 40, 40000);
        b.service("Pediatria", "Vacinação e Acompanhamento", 20, 22000);
        b.service("Clínica Geral", "Consulta Clínica", 30, 28000);
        b.service("Clínica Geral", "Retorno Clínico", 20, 0);
        b.service("Clínica Geral", "Teleconsulta Clínica", 20, 20000);

        b.insurance("Plano Ipê Saúde", "Rede Cuidar+", "Lumen Saúde");
        b.patients(26, "11");

        Professional ricardo = b.professional("Dr. Ricardo Menezes", "Cardiologia", "142.890", "SP",
                "Consulta Cardiológica", "Eletrocardiograma (ECG)", "Check-up Cardiovascular");
        b.schedule(ricardo, jardins, "Consultório 01", WEEKDAYS, "08:00", "17:00", "12:00", "13:00");

        Professional camila = b.professional("Dra. Camila Arantes", "Dermatologia", "189.412", "SP",
                "Consulta Dermatológica", "Mapeamento de Pintas", "Procedimento Laser CO2");
        b.schedule(camila, jardins, "Sala de Procedimentos", EnumSet.of(TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY),
                "09:00", "17:00", "12:30", "13:30");
        // Férias do 3º ao 5º dia a partir de hoje: aparece como bloqueio na grade.
        b.block(camila, jardins, 3, 5, "Férias");

        Professional felipe = b.professional("Dr. Felipe Duarte", "Ortopedia", "156.233", "SP",
                "Consulta Ortopédica", "Infiltração Articular", "Retorno Pós-Cirúrgico");
        b.schedule(felipe, jardins, "Consultório 02", EnumSet.of(MONDAY, WEDNESDAY, FRIDAY), "13:00", "19:00", null, null);
        b.schedule(felipe, jardins, "Consultório 02", EnumSet.of(TUESDAY, THURSDAY), "08:00", "12:00", null, null);

        Professional livia = b.professional("Dra. Lívia Furtado", "Pediatria", "171.045", "SP",
                "Puericultura e Crescimento", "Consulta de Urgência Pediátrica", "Vacinação e Acompanhamento");
        b.schedule(livia, jardins, "Consultório 03", EnumSet.of(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY),
                "07:30", "13:30", null, null);
        b.schedule(livia, jardins, "Consultório 03", EnumSet.of(SUNDAY), "08:00", "12:00", null, null);

        Professional andre = b.professional("Dr. André Sampaio", "Clínica Geral", "12.873", "PA",
                "Consulta Clínica", "Retorno Clínico", "Teleconsulta Clínica");
        b.schedule(andre, umarizal, "Consultório 01", WEEKDAYS, "08:00", "18:00", "12:00", "13:30");
        b.schedule(andre, umarizal, "Consultório 01", EnumSet.of(SATURDAY, SUNDAY), "08:00", "13:00", null, null);

        Professional paula = b.professional("Dra. Paula Nogueira", "Dermatologia", "9.921", "PA",
                "Consulta Dermatológica", "Mapeamento de Pintas");
        b.schedule(paula, umarizal, "Consultório 02", EnumSet.of(MONDAY, WEDNESDAY, THURSDAY, SATURDAY),
                "09:00", "16:00", "12:00", "13:00");

        b.generateAppointments();
    }

    private void seedAurora(Builder b) {
        b.clinic(AURORA_ID, "Centro Médico Aurora", "aurora", 12);
        Unit centro = b.unit("Unidade Centro", "Manaus", "AM", "America/Manaus");
        Unit savassi = b.unit("Unidade Savassi", "Belo Horizonte", "MG", "America/Sao_Paulo");
        b.rooms(centro, "Sala 101", "Sala 102", "Sala 103");
        b.rooms(savassi, "Sala 201", "Sala 202");

        b.service("Cardiologia", "Consulta Cardiológica", 40, 35000);
        b.service("Cardiologia", "Ecocardiograma", 40, 48000);
        b.service("Ginecologia", "Consulta Ginecológica", 40, 39000);
        b.service("Ginecologia", "Coleta de Preventivo", 20, 18000);
        b.service("Clínica Geral", "Consulta Clínica", 30, 25000);
        b.service("Clínica Geral", "Teleconsulta Clínica", 20, 19000);
        b.service("Clínica Geral", "Retorno Clínico", 20, 0);
        b.service("Ortopedia", "Consulta Ortopédica", 40, 34000);
        b.service("Ortopedia", "Retorno Ortopédico", 20, 0);

        b.insurance("Ciclo Vital", "Rede Cuidar+", "Sempre Bem Saúde");
        b.patients(22, "92");

        Professional juliana = b.professional("Dra. Juliana Prado", "Ginecologia", "8.742", "AM",
                "Consulta Ginecológica", "Coleta de Preventivo");
        b.schedule(juliana, centro, "Sala 101", WEEKDAYS, "08:00", "16:00", "12:00", "13:00");

        Professional henrique = b.professional("Dr. Henrique Lobo", "Ortopedia", "6.620", "AM",
                "Consulta Ortopédica", "Retorno Ortopédico");
        b.schedule(henrique, centro, "Sala 102", EnumSet.of(MONDAY, TUESDAY, THURSDAY, SATURDAY), "07:00", "13:00", null, null);

        // Plantão noturno em Manaus (UTC-4), todos os dias até 23:59.
        // A teleconsulta das 23:30 em Manaus já é 00:30 do dia seguinte em São Paulo:
        // é o caso que demonstra a virada de dia entre fusos.
        Professional marcos = b.professional("Dr. Marcos Tavares", "Clínica Geral", "7.315", "AM",
                "Teleconsulta Clínica", "Retorno Clínico", "Consulta Clínica");
        b.schedule(marcos, centro, "Sala 103", EVERY_DAY, "16:00", "23:59", "19:00", "19:30");
        b.lateNightTelemedicine(marcos, centro, "Teleconsulta Clínica", LocalTime.of(23, 30));

        Professional renata = b.professional("Dra. Renata Queiroz", "Cardiologia", "54.410", "MG",
                "Consulta Cardiológica", "Ecocardiograma");
        b.schedule(renata, savassi, "Sala 201", WEEKDAYS, "08:00", "17:00", "12:00", "13:00");

        Professional gustavo = b.professional("Dr. Gustavo Brandão", "Clínica Geral", "61.877", "MG",
                "Consulta Clínica", "Retorno Clínico", "Teleconsulta Clínica");
        b.schedule(gustavo, savassi, "Sala 202", EVERY_DAY, "09:00", "15:00", "12:00", "12:30");

        b.generateAppointments();
    }

    // ===================================================================== construtor dos dados

    /** Guarda o estado de uma clínica enquanto ela é montada. */
    private final class Builder {

        private final Instant now;
        private final Random random;
        private Clinic clinic;
        private final Map<String, Room> roomsByKey = new HashMap<>();
        private final Map<UUID, Room> roomsById = new HashMap<>();
        private final Map<UUID, Unit> unitsById = new HashMap<>();
        private final Map<String, Specialty> specialtiesByName = new HashMap<>();
        private final Map<String, MedicalService> servicesByName = new HashMap<>();
        private final List<InsurancePlan> plans = new ArrayList<>();
        private final List<Patient> patientList = new ArrayList<>();
        private final Map<UUID, List<String>> servicesOfProfessional = new HashMap<>();
        private final List<WorkSchedule> scheduleList = new ArrayList<>();
        private final Map<UUID, Professional> professionalsById = new HashMap<>();
        private final Map<UUID, List<InstantRange>> blocksByProfessional = new HashMap<>();
        private final Map<UUID, List<InstantRange>> busyByProfessional = new HashMap<>();
        private final Map<UUID, List<InstantRange>> busyByPatient = new HashMap<>();

        Builder(Instant now, Random random) {
            this.now = now;
            this.random = random;
        }

        void clinic(UUID id, String name, String slug, int cancellationHours) {
            clinic = clinics.save(new Clinic(id, name, slug, cancellationHours));
        }

        Unit unit(String name, String city, String state, String zone) {
            Unit unit = units.save(new Unit(UUID.randomUUID(), clinic.getId(), name, city, state, ZoneId.of(zone)));
            unitsById.put(unit.getId(), unit);
            return unit;
        }

        void rooms(Unit unit, String... names) {
            for (String name : names) {
                Room room = rooms.save(new Room(UUID.randomUUID(), clinic.getId(), unit.getId(), name));
                roomsByKey.put(unit.getName() + "/" + name, room);
                roomsById.put(room.getId(), room);
            }
        }

        void service(String specialtyName, String name, int minutes, int priceCents) {
            Specialty specialty = specialtiesByName.computeIfAbsent(specialtyName,
                    n -> specialties.save(new Specialty(UUID.randomUUID(), clinic.getId(), n)));
            servicesByName.put(name, services.save(
                    new MedicalService(UUID.randomUUID(), clinic.getId(), specialty, name, minutes, priceCents)));
        }

        void insurance(String... names) {
            for (String name : names) {
                plans.add(insurancePlans.save(new InsurancePlan(UUID.randomUUID(), clinic.getId(), name)));
            }
        }

        void patients(int count, String areaCode) {
            for (int i = 0; i < count; i++) {
                String first = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)];
                String name = first + " " + LAST_NAMES[random.nextInt(LAST_NAMES.length)] + " "
                        + LAST_NAMES[random.nextInt(LAST_NAMES.length)];
                String cpf = Cpf.withCheckDigits("%09d".formatted(random.nextInt(1_000_000_000)));
                LocalDate birth = LocalDate.of(1950 + random.nextInt(70), 1 + random.nextInt(12), 1 + random.nextInt(28));
                String phone = "(%s) 9%04d-%04d".formatted(areaCode, random.nextInt(10_000), random.nextInt(10_000));
                // example.com é um domínio reservado para exemplos: nenhum e-mail real.
                String email = java.text.Normalizer.normalize(first.toLowerCase(), java.text.Normalizer.Form.NFD)
                        .replaceAll("[^a-z]", "") + "." + cpf.substring(0, 4) + "@example.com";
                InsurancePlan plan = random.nextInt(10) < 7 ? plans.get(random.nextInt(plans.size())) : null;
                String member = plan == null ? null : "%010d".formatted(random.nextInt(1_000_000_000));
                patientList.add(patients.save(new Patient(clinic.getId(), name, cpf, birth, phone, email, plan, member)));
            }
        }

        Professional professional(String name, String specialtyName, String number, String state, String... serviceNames) {
            Professional p = professionals.save(new Professional(UUID.randomUUID(), clinic.getId(),
                    specialtiesByName.get(specialtyName), name, "CRM", number, state));
            for (String serviceName : serviceNames) {
                links.save(new ProfessionalServiceLink(clinic.getId(), p.getId(), servicesByName.get(serviceName).getId()));
            }
            servicesOfProfessional.put(p.getId(), List.of(serviceNames));
            professionalsById.put(p.getId(), p);
            return p;
        }

        void schedule(Professional p, Unit unit, String roomName, Set<DayOfWeek> days,
                      String start, String end, String breakStart, String breakEnd) {
            Room room = roomsByKey.get(unit.getName() + "/" + roomName);
            for (DayOfWeek day : days) {
                scheduleList.add(schedules.save(new WorkSchedule(clinic.getId(), p.getId(), unit.getId(), room.getId(), day,
                        LocalTime.parse(start), LocalTime.parse(end),
                        breakStart == null ? null : LocalTime.parse(breakStart),
                        breakEnd == null ? null : LocalTime.parse(breakEnd))));
            }
        }

        /** Bloqueio de dias inteiros (no fuso da unidade), contados a partir de hoje. */
        void block(Professional p, Unit unit, int fromDay, int toDay, String reason) {
            LocalDate today = TimeZones.today(now, unit.getZone());
            Instant start = TimeZones.dayRange(today.plusDays(fromDay), unit.getZone()).start();
            Instant end = TimeZones.dayRange(today.plusDays(toDay), unit.getZone()).end();
            blocks.save(new ScheduleBlock(clinic.getId(), p.getId(), start, end, reason));
            blocksByProfessional.computeIfAbsent(p.getId(), k -> new ArrayList<>()).add(new InstantRange(start, end));
        }

        /** Teleconsulta num horário fixo da noite, em todos os dias da janela da demo. */
        void lateNightTelemedicine(Professional p, Unit unit, String serviceName, LocalTime time) {
            LocalDate today = TimeZones.today(now, unit.getZone());
            MedicalService service = servicesByName.get(serviceName);
            for (int d = -1; d <= 7; d++) {
                Instant start = TimeZones.toInstant(today.plusDays(d), time, unit.getZone());
                Patient patient = pickPatient(InstantRange.of(start, service.getDuration()));
                if (patient != null) {
                    create(p, unit, null, patient, service, AppointmentType.TELEMEDICINA, start);
                }
            }
        }

        /** Preenche a agenda de cada profissional, de ontem até hoje + 7 dias (no fuso da unidade). */
        void generateAppointments() {
            for (WorkSchedule ws : scheduleList) {
                Unit unit = unitsById.get(ws.getUnitId());
                ZoneId zone = unit.getZone();
                LocalDate today = TimeZones.today(now, zone);
                Professional p = professionalsById.get(ws.getProfessionalId());
                Room room = ws.getRoomId().map(roomsById::get).orElse(null);
                List<MedicalService> offered = servicesOfProfessional.get(p.getId()).stream()
                        .map(servicesByName::get).toList();
                DayShift shift = new DayShift(ws.getStartTime(), ws.getEndTime(),
                        ws.getBreakStart().orElse(null), ws.getBreakEnd().orElse(null));

                for (int d = -1; d <= 7; d++) {
                    LocalDate date = today.plusDays(d);
                    if (date.getDayOfWeek() != ws.getDayOfWeek()) {
                        continue;
                    }
                    for (InstantRange window : AvailabilityCalculator.workingWindows(date, zone, List.of(shift))) {
                        fillWindow(p, unit, room, offered, window);
                    }
                }
            }
        }

        private void fillWindow(Professional p, Unit unit, Room room, List<MedicalService> offered, InstantRange window) {
            Instant cursor = window.start();
            while (cursor.isBefore(window.end())) {
                MedicalService service = offered.get(random.nextInt(offered.size()));
                InstantRange range = InstantRange.of(cursor, service.getDuration());
                boolean fits = !range.end().isAfter(window.end()) && isFree(p.getId(), range);
                // ~65% dos horários ocupados: sobra espaço livre para testar a demo.
                if (fits && random.nextInt(100) < 65) {
                    Patient patient = pickPatient(range);
                    if (patient != null) {
                        create(p, unit, room, patient, service, typeOf(service), cursor);
                        cursor = range.end();
                        continue;
                    }
                }
                cursor = cursor.plus(fits ? service.getDuration() : Duration.ofMinutes(15));
            }
        }

        private AppointmentType typeOf(MedicalService service) {
            if (service.getName().startsWith("Tele")) {
                return AppointmentType.TELEMEDICINA;
            }
            return service.getName().startsWith("Retorno") ? AppointmentType.RETORNO : AppointmentType.PRESENCIAL;
        }

        private boolean isFree(UUID professionalId, InstantRange range) {
            return busyByProfessional.getOrDefault(professionalId, List.of()).stream().noneMatch(range::overlaps)
                    && blocksByProfessional.getOrDefault(professionalId, List.of()).stream().noneMatch(range::overlaps);
        }

        private Patient pickPatient(InstantRange range) {
            for (int attempt = 0; attempt < 10; attempt++) {
                Patient candidate = patientList.get(random.nextInt(patientList.size()));
                if (busyByPatient.getOrDefault(candidate.getId(), List.of()).stream().noneMatch(range::overlaps)) {
                    return candidate;
                }
            }
            return null;
        }

        /** Cria o agendamento e o leva a um status coerente com o horário, gravando o histórico. */
        private void create(Professional p, Unit unit, Room room, Patient patient, MedicalService service,
                            AppointmentType type, Instant start) {
            Appointment a = Appointment.schedule(clinic.getId(), unit, p, room, patient, service,
                    patient.getInsurancePlan(), type, start,
                    random.nextInt(3) == 0 ? NOTES[random.nextInt(NOTES.length)] : null, random.nextBoolean(), null);
            Instant end = a.getEndsAt();
            CancellationPolicy policy = new CancellationPolicy(clinic.getCancellationMinHours());
            List<StatusChange> changes = new ArrayList<>();
            List<Instant> when = new ArrayList<>();
            changes.add(new StatusChange(null, AppointmentStatus.AGENDADO, "Agendamento criado"));
            when.add(start.minus(Duration.ofDays(2 + random.nextInt(10))));

            int roll = random.nextInt(100);
            boolean occupies = true;
            if (!end.isAfter(now)) {
                // Já terminou: concluída, falta ou cancelada antes.
                if (roll < 8) {
                    Instant at = start.minus(Duration.ofHours(2 + random.nextInt(40)));
                    changes.add(a.cancel(CANCEL_REASONS[random.nextInt(CANCEL_REASONS.length)], at, policy));
                    when.add(at);
                    occupies = false;
                } else {
                    Instant confirmedAt = start.minus(Duration.ofDays(1));
                    changes.add(a.confirm(confirmedAt));
                    when.add(confirmedAt);
                    if (roll < 20) {
                        Instant at = start.plus(Duration.ofMinutes(20));
                        changes.add(a.markNoShow(at));
                        when.add(at);
                    } else {
                        changes.add(a.start(start));
                        when.add(start);
                        changes.add(a.complete());
                        when.add(end);
                    }
                }
            } else if (!start.isAfter(now)) {
                // Acontecendo agora.
                Instant confirmedAt = start.minus(Duration.ofDays(1));
                changes.add(a.confirm(confirmedAt));
                when.add(confirmedAt);
                changes.add(a.start(start));
                when.add(start);
            } else if (roll < 6) {
                // Futuro, cancelado (às vezes dentro do prazo: cancelamento tardio).
                Instant at = earliest(now, start.minus(Duration.ofHours(random.nextInt(48))));
                changes.add(a.cancel(CANCEL_REASONS[random.nextInt(CANCEL_REASONS.length)], at, policy));
                when.add(at);
                occupies = false;
            } else if (roll < 60) {
                // Futuro confirmado; o restante fica AGENDADO (aguardando confirmação).
                Instant at = earliest(now, start.minus(Duration.ofDays(1)));
                changes.add(a.confirm(at));
                when.add(at);
            }

            appointments.save(a);
            for (int i = 0; i < changes.size(); i++) {
                StatusChange c = changes.get(i);
                history.save(new AppointmentStatusHistory(clinic.getId(), a.getId(), c.from(), c.to(), demoUser,
                        earliest(now, when.get(i)), c.reason()));
            }
            // Cancelados liberam o horário (igual à constraint do banco).
            if (occupies) {
                busyByProfessional.computeIfAbsent(p.getId(), k -> new ArrayList<>()).add(a.getRange());
                busyByPatient.computeIfAbsent(patient.getId(), k -> new ArrayList<>()).add(a.getRange());
            }
        }

        private static Instant earliest(Instant a, Instant b) {
            return a.isBefore(b) ? a : b;
        }
    }
}
