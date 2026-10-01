package com.questify.repository;

import com.questify.model.AppUser;
import com.questify.model.Quiz;
import com.questify.model.Result;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResultRepository extends JpaRepository<Result, Long> {
    boolean existsByUserAndQuiz(AppUser user, Quiz quiz);
    Optional<Result> findByUserAndQuiz(AppUser user, Quiz quiz);
    List<Result> findByUserOrderBySubmittedAtDesc(AppUser user);
    List<Result> findAllByOrderByScoreDescSubmittedAtAsc();
}
