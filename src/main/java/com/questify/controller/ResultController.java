package com.questify.controller;

import com.questify.model.*;
import com.questify.repository.*;
import com.questify.security.CurrentUser;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class ResultController {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final ResultRepository resultRepository;
    private final StudentAnswerRepository studentAnswerRepository;
    private final CurrentUser currentUser;

    @PostMapping("/result")
    @Transactional
    public String submitResult(@RequestParam("quiz_id") Long quizId,
                                HttpServletRequest request,
                                Authentication authentication,
                                Model model) {

        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new EntityNotFoundException("Quiz not found"));

        AppUser user = currentUser.get(authentication);

        if (resultRepository.existsByUserAndQuiz(user, quiz)) {
            return "redirect:/student-dashboard";
        }

        var questions = questionRepository.findByQuiz(quiz);

        Result result = new Result();
        result.setUser(user);
        result.setQuiz(quiz);
        result.setScore(0);
        result.setTotal(questions.size());
        result = resultRepository.save(result);

        int score = 0;
        for (Question q : questions) {
            String selected = request.getParameter("q" + q.getId());

            if (selected != null && selected.equals(q.getCorrectOption())) {
                score++;
            }

            Map<String, String> optionMap = optionMap(q);
            String selectedText = optionMap.getOrDefault(selected, "Not Attempted");
            String correctText = optionMap.getOrDefault(q.getCorrectOption(), "Not Available");

            StudentAnswer answer = new StudentAnswer();
            answer.setResult(result);
            answer.setQuestion(q);
            answer.setSelectedAnswer(selectedText);
            answer.setCorrectAnswer(correctText);
            studentAnswerRepository.save(answer);
        }

        result.setScore(score);
        resultRepository.save(result);

        model.addAttribute("score", score);
        model.addAttribute("total", questions.size());
        model.addAttribute("quiz", quiz);
        return "result";
    }

    private Map<String, String> optionMap(Question q) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("option1", q.getOption1());
        map.put("option2", q.getOption2());
        map.put("option3", q.getOption3());
        map.put("option4", q.getOption4());
        return map;
    }
}
