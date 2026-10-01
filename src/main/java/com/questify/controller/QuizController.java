package com.questify.controller;

import com.questify.model.AppUser;
import com.questify.model.Quiz;
import com.questify.repository.QuestionRepository;
import com.questify.repository.QuizRepository;
import com.questify.repository.ResultRepository;
import com.questify.security.CurrentUser;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
@RequiredArgsConstructor
public class QuizController {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final ResultRepository resultRepository;
    private final CurrentUser currentUser;

    @GetMapping("/quiz-page/{quizId}")
    public String quizPage(@PathVariable Long quizId, Authentication authentication, Model model) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new EntityNotFoundException("Quiz not found"));

        AppUser user = currentUser.get(authentication);
        boolean alreadyAttempted = resultRepository.existsByUserAndQuiz(user, quiz);

        if (alreadyAttempted) {
            model.addAttribute("quiz", quiz);
            return "already_attempted";
        }

        model.addAttribute("quiz", quiz);
        model.addAttribute("questions", questionRepository.findByQuiz(quiz));
        return "quizpage";
    }
}
