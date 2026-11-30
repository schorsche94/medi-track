package com.schorsche94.medi_track.service.impl;

import com.schorsche94.medi_track.domain.entity.UserEntity;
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
        schedule.setUser(UserEntity.builder().chatId(chatId).build());
        Schedule created = repository.createSchedule(schedule);
        log.info("Created schedule {} for chat {}", created.getId(), chatId);
        return created;
    }

    @Override
    public Schedule updateSchedule(Schedule schedule, Long chatId) {
        Schedule existing = getSchedule(String.valueOf(schedule.getId()), chatId);
        if (existing == null) {
            throw new IllegalArgumentException("Schedule not found");
        }
        schedule.setUser(UserEntity.builder().chatId(chatId).build());
        Schedule updated = repository.updateSchedule(schedule);
        log.info("Updated schedule {} for chat {}", updated.getId(), chatId);
        return updated;
    }

    @Override
    public Schedule getSchedule(String id, Long chatId) {
        Schedule schedule = repository.getSchedule(id);
        if (schedule == null || schedule.getUser() == null || !chatId.equals(schedule.getUser().getChatId())) {
            return null;
        }
        return schedule;
    }

    @Override
    public void deleteSchedule(String id, Long chatId) {
        if (getSchedule(id, chatId) == null) {
            throw new IllegalArgumentException("Schedule not found");
        }
        repository.deleteSchedule(id);
        log.info("Deleted schedule {} for chat {}", id, chatId);
    }

    @Override
    public List<Schedule> getSchedulesByMedicationId(Long chatId, Long medicationId) {
        return repository.getSchedulesByMedicationId(chatId, medicationId);
    }

}
