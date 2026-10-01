package com.questify.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Mirrors quizApp.models.Quiz. The unique join `code` is generated the same
 * way as the Django version: 6 random uppercase letters/digits, retried on
 * collision (see QuizService#generateUniqueCode).
 */
@Entity
@Table(name = "quiz")
@Getter
@Setter
@NoArgsConstructor
public class Quiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, unique = true, length = 10)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private AppUser createdBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** In minutes, same default as the Django model. */
    @Column(nullable = false)
    private Integer timeLimit = 10;

    /**
     * New field (not present in the original Django model): records what the
     * quiz was generated from ("Topic: Photosynthesis" / "PDF: notes.pdf"),
     * shown on the confirmation page after AI generation. Null for quizzes
     * that aren't AI-generated.
     */
    @Column(length = 255)
    private String source;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Question> questions = new ArrayList<>();

    public void setCode(String code) {
        this.code = code == null ? null : code.toUpperCase();
    }
}
