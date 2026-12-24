package com.schorsche94.medi_track.telegram_bot.client;

import com.schorsche94.medi_track.api.dto.LookupResponseDto;
import com.schorsche94.medi_track.api.dto.MedicationIntakeResponseDto;
import com.schorsche94.medi_track.api.dto.MedicationIntakeStatusRequestDto;
import com.schorsche94.medi_track.api.dto.MedicationRequestDto;
import com.schorsche94.medi_track.api.dto.MedicationResponseDto;
import com.schorsche94.medi_track.api.dto.ScheduleRequestDto;
import com.schorsche94.medi_track.api.dto.ScheduleResponseDto;
import com.schorsche94.medi_track.api.dto.UserRequestDto;
import com.schorsche94.medi_track.domain.model.Medication;
import com.schorsche94.medi_track.domain.model.MedicationCategory;
import com.schorsche94.medi_track.domain.model.MedicationForm;
import com.schorsche94.medi_track.domain.model.MedicationIntake;
import com.schorsche94.medi_track.domain.model.Schedule;
import com.schorsche94.medi_track.domain.mongodb.enums.IntakeStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;

@Component
public class BotApiClient {
    private static final ParameterizedTypeReference<List<MedicationResponseDto>> MEDICATION_LIST = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<LookupResponseDto>> LOOKUP_LIST = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<ScheduleResponseDto>> SCHEDULE_LIST = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<MedicationIntakeResponseDto>> INTAKE_LIST = new ParameterizedTypeReference<>() {};

    private final RestClient api;
    private final BotApiMapper mapper;

    public BotApiClient(@Value("${bot.api.base-url:http://localhost:8080}") String apiBaseUrl,
                        KeycloakTokenProvider tokenProvider,
                        BotApiMapper mapper) {
        this.mapper = mapper;
        this.api = RestClient.builder()
                .baseUrl(apiBaseUrl)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().setBearerAuth(tokenProvider.accessToken());
                    return execution.execute(request, body);
                })
                .requestInterceptor(new OutgoingRequestLoggingInterceptor("API"))
                .build();
    }

    public void createUser(Long chatId, String firstName, String lastName, String username) {
        api.post().uri("/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new UserRequestDto(chatId, firstName, lastName, username))
                .retrieve().toBodilessEntity();
    }

    public List<Medication> medications(Long chatId) {
        return getList(withChatId("/v1/medication", chatId), MEDICATION_LIST).stream()
                .map(mapper::toMedication).toList();
    }

    public Medication medication(String id, Long chatId) {
        MedicationResponseDto response = api.get()
                .uri(withChatId("/v1/medication/" + id, chatId))
                .retrieve().body(MedicationResponseDto.class);
        return mapper.toMedication(response);
    }

    public Medication createMedication(Medication medication, Long chatId) {
        return saveMedication(HttpMethod.POST, "/v1/medication", medication, chatId);
    }

    public Medication updateMedication(Medication medication, Long chatId) {
        return saveMedication(HttpMethod.PUT, "/v1/medication/" + medication.getId(), medication, chatId);
    }

    public void deleteMedication(String id, Long chatId) {
        api.delete().uri(withChatId("/v1/medication/" + id, chatId)).retrieve().toBodilessEntity();
    }

    public List<MedicationForm> forms() {
        return getList("/v1/medication/forms", LOOKUP_LIST).stream().map(mapper::toForm).toList();
    }

    public List<MedicationCategory> categories() {
        return getList("/v1/medication/categories", LOOKUP_LIST).stream().map(mapper::toCategory).toList();
    }

    public List<Schedule> schedulesByMedication(Long chatId, Long medicationId) {
        String path = "/v1/schedules/medication/" + medicationId;
        return getList(withChatId(path, chatId), SCHEDULE_LIST).stream().map(mapper::toSchedule).toList();
    }

    public Schedule createSchedule(Schedule schedule, Long chatId) {
        return saveSchedule(HttpMethod.POST, "/v1/schedules", schedule, chatId);
    }

    public Schedule updateSchedule(Schedule schedule, Long chatId) {
        return saveSchedule(HttpMethod.PUT, "/v1/schedules/" + schedule.getId(), schedule, chatId);
    }

    public void deleteSchedule(String id, Long chatId) {
        api.delete().uri(withChatId("/v1/schedules/" + id, chatId)).retrieve().toBodilessEntity();
    }

    public List<MedicationIntake> todayIntakes(Long chatId) {
        return getList(withChatId("/v1/medication-intakes", chatId), INTAKE_LIST).stream()
                .map(mapper::toIntake).toList();
    }

    public void setIntakeStatus(String id, Long chatId, IntakeStatus status) {
        api.post().uri(withChatId("/v1/medication-intakes/" + id + "/status", chatId))
                .contentType(MediaType.APPLICATION_JSON)
                .body(new MedicationIntakeStatusRequestDto(status))
                .retrieve().toBodilessEntity();
    }

    private Medication saveMedication(HttpMethod method, String path, Medication medication, Long chatId) {
        MedicationRequestDto request = new MedicationRequestDto(
                medication.getName(), medication.getActiveSubstance(), medication.getDosage(),
                idOf(medication.getForm()), idOf(medication.getCategory()),
                medication.getDescription(), medication.getInstructions());
        MedicationResponseDto response = api.method(method)
                .uri(withChatId(path, chatId))
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve().body(MedicationResponseDto.class);
        return mapper.toMedication(response);
    }

    private Schedule saveSchedule(HttpMethod method, String path, Schedule schedule, Long chatId) {
        ScheduleRequestDto request = new ScheduleRequestDto(
                Long.valueOf(schedule.getMedicine().getId()), schedule.getStartDate(), schedule.getDurationDays(),
                schedule.getEndDate(), schedule.getFrequencyPerDay(), schedule.getScheduledTimes(),
                schedule.getIntervalDays(), schedule.getPauseDays(), schedule.getIntakeInstruction(),
                schedule.getCustomInstruction(), schedule.getStatus());
        ScheduleResponseDto response = api.method(method)
                .uri(withChatId(path, chatId))
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve().body(ScheduleResponseDto.class);
        return mapper.toSchedule(response);
    }

    private <T> List<T> getList(String path, ParameterizedTypeReference<List<T>> responseType) {
        List<T> response = api.get().uri(path).retrieve().body(responseType);
        return response == null ? List.of() : response;
    }

    private String withChatId(String path, Long chatId) {
        return UriComponentsBuilder.fromPath(path).queryParam("chatId", chatId).build().toUriString();
    }

    private Long idOf(MedicationForm form) { return form == null ? null : form.getId(); }
    private Long idOf(MedicationCategory category) { return category == null ? null : category.getId(); }
}
