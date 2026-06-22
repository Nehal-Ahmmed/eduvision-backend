package com.academicproject.eduvisionbackend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

import com.academicproject.eduvisionbackend.dto.CourseCreateDto;
import com.academicproject.eduvisionbackend.dto.CourseResponseDto;
import com.academicproject.eduvisionbackend.entity.Course;
import com.academicproject.eduvisionbackend.entity.User;
import com.academicproject.eduvisionbackend.repository.CourseRepository;
import com.academicproject.eduvisionbackend.repository.UserRepository;

@Service
public class CourseService {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    private User getCurrentUser() {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
    }

    @Transactional
    public CourseResponseDto createCourse(CourseCreateDto dto) {
        User user = getCurrentUser();
        Course course = Course.builder()                 
                .code(dto.getCode())
                .title(dto.getTitle())
                .credits(dto.getCredits())
                .ctMarks(dto.getCtMarks())
                .user(user)
                .build();
        Course saved = courseRepository.save(course);
        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public List<CourseResponseDto> getAllCourses() {
        User user = getCurrentUser();
        return courseRepository.findByUser(user).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public CourseResponseDto updateCourse(Long id, CourseCreateDto dto) {
        Course course = courseRepository.findById(id).orElseThrow();
        if (!course.getUser().getId().equals(getCurrentUser().getId())) {
            throw new RuntimeException("Unauthorized");
        }
        
        course.setCode(dto.getCode());
        course.setTitle(dto.getTitle());
        course.setCredits(dto.getCredits());
        course.setCtMarks(dto.getCtMarks());
        
        return mapToDto(courseRepository.save(course));
    }

    public void deleteCourse(Long id) {
        Course course = courseRepository.findById(id).orElseThrow();
        if (!course.getUser().getId().equals(getCurrentUser().getId())) {
            throw new RuntimeException("Unauthorized");
        }
        courseRepository.delete(course);
    }

    private CourseResponseDto mapToDto(Course course) {
        return CourseResponseDto.builder()
                .id(course.getId())
                .code(course.getCode())
                .title(course.getTitle())
                .credits(course.getCredits())
                .ctMarks(course.getCtMarks())
                .build();
    }
}
