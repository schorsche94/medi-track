package com.schorsche94.medi_track.service.impl;

import com.schorsche94.medi_track.domain.model.User;
import com.schorsche94.medi_track.domain.repository.UserRepository;
import com.schorsche94.medi_track.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    @Autowired
    private UserRepository repository;

    @Override
    public List<User> getUsers() {
        return List.of();
    }

    @Override
    public User createUser(User user) {
        User created = repository.createUser(user);
        log.info("Created user {}", created.getChatId());
        return created;
    }

    @Override
    public User updateUser(User user) {
        return null;
    }

    @Override
    public User getUser(String id) {
        return null;
    }

    @Override
    public void deleteUser(String id) {

    }
}
