package com.schorsche94.medi_track.service.impl;

import com.schorsche94.medi_track.domain.model.Schedule;
import com.schorsche94.medi_track.domain.repository.ScheduleRepository;
import com.schorsche94.medi_track.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl implements ScheduleService {

    private static final Logger log = LoggerFactory.getLogger(ScheduleServiceImpl.class);

    private final ScheduleRepository repository;

    @Override
    public List<Schedule> getSchedules(Long chatId) {
        return repository.getSchedules(chatId);
    }

    @Override
    public Schedule createSchedule(Schedule schedule, Long chatId) {
        schedule.setUser(com.schorsche94.medi_track.domain.entity.UserEntity.builder().chatId(chatId).build());
        Schedule created = repository.createSchedule(schedule);
        log.info("Created schedule {} for chat {}", created.getId(), chatId);
        return created;
    }

    @Override
    public Schedule updateSchedule(Schedule schedule, Long chatId) {
        schedule.setUser(com.schorsche94.medi_track.domain.entity.UserEntity.builder().chatId(chatId).build());
        Schedule updated = repository.updateSchedule(schedule);
        log.info("Updated schedule {} for chat {}", updated.getId(), chatId);
        return updated;
    }

    @Override
    public Schedule getSchedule(String id, Long chatId) {
        return repository.getSchedule(id);
    }

    @Override
    public void deleteSchedule(String id, Long chatId) throws Exception {
        repository.deleteSchedule(id);
        log.info("Deleted schedule {} for chat {}", id, chatId);
    }

    @Override
    public List<Schedule> getSchedulesByMedicationId(Long chatId, Long medicationId) {
        return repository.getSchedulesByMedicationId(chatId, medicationId);
    }

}
