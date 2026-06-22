package com.academicproject.eduvisionbackend.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "courses")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code;
    private String title;
    private Double credits;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "course_ct_marks", joinColumns = @JoinColumn(name = "course_id"))
    @OrderColumn(name = "ct_index")
    @Column(name = "mark")
    private List<Double> ctMarks;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
}
