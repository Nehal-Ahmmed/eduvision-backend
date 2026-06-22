package com.academicproject.eduvisionbackend.service;

import com.academicproject.eduvisionbackend.entity.AiHistory;
import com.academicproject.eduvisionbackend.entity.User;
import com.academicproject.eduvisionbackend.repository.AiHistoryRepository;
import com.academicproject.eduvisionbackend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AiHistoryService {

    @Autowired
    private AiHistoryRepository aiHistoryRepository;

    @Autowired
    private UserRepository userRepository;

    private User getCurrentUser() {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
    }

    @Transactional(readOnly = true)
    public List<AiHistory> getHistory() {
        User user = getCurrentUser();
        return aiHistoryRepository.findByUserOrderByCreatedAtDesc(user);
    }

    @Transactional
    public AiHistory saveHistory(String prompt, String responseJson, String style, String lang, String format) {
        User user = getCurrentUser();
        AiHistory history = AiHistory.builder()
                .user(user)
                .prompt(prompt)
                .responseJson(responseJson)
                .style(style)
                .lang(lang)
                .format(format)
                .build();
        return aiHistoryRepository.save(history);
    }

    @Transactional
    public void clearHistory() {
        User user = getCurrentUser();
        aiHistoryRepository.deleteByUser(user);
    }
}
