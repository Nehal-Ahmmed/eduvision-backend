package com.academicproject.eduvisionbackend.repository;

import com.academicproject.eduvisionbackend.entity.AiHistory;
import com.academicproject.eduvisionbackend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AiHistoryRepository extends JpaRepository<AiHistory, Long> {
    List<AiHistory> findByUserOrderByCreatedAtDesc(User user);
    void deleteByUser(User user);
}
