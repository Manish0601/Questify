package com.questify.controller;

import com.questify.model.Quiz;
import com.questify.repository.QuizRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final QuizRepository quizRepository;

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @PostMapping("/")
    public String joinQuiz(@RequestParam("quiz_code") String quizCode, Model model) {
        String code = quizCode == null ? "" : quizCode.trim().toUpperCase();
        Optional<Quiz> quiz = quizRepository.findByCode(code);

        if (quiz.isEmpty()) {
            model.addAttribute("error", "Invalid quiz code");
            return "home";
        }

        return "redirect:/quiz-page/" + quiz.get().getId();
    }
}
