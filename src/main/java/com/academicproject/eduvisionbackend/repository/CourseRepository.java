package com.academicproject.eduvisionbackend.repository;

import com.academicproject.eduvisionbackend.entity.Course;
import com.academicproject.eduvisionbackend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByUser(User user);
}
