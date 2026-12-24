package com.schorsche94.medi_track.telegram_bot.service;

import com.schorsche94.medi_track.telegram_bot.client.BotApiClient;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.chat.Chat;

@Service
public class TelegramUserService {

    @Autowired
    private BotApiClient apiClient;

    @SneakyThrows
    public void addUser(Chat chat) {
        // TODO: check if already exists
        apiClient.createUser(chat.getId(), chat.getFirstName(), chat.getLastName(), chat.getUserName());
    }
}
