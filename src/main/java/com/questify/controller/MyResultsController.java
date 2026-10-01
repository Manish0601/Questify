package com.questify.controller;

import com.questify.dto.ResultWithAnswers;
import com.questify.model.AppUser;
import com.questify.model.Result;
import com.questify.repository.ResultRepository;
import com.questify.repository.StudentAnswerRepository;
import com.questify.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class MyResultsController {

    private final ResultRepository resultRepository;
    private final StudentAnswerRepository studentAnswerRepository;
    private final CurrentUser currentUser;

    @GetMapping("/my-results")
    public String myResults(Authentication authentication, Model model) {
        AppUser user = currentUser.get(authentication);
        List<Result> results = resultRepository.findByUserOrderBySubmittedAtDesc(user);

        List<ResultWithAnswers> resultsWithAnswers = results.stream()
                .map(r -> new ResultWithAnswers(r, studentAnswerRepository.findByResult(r)))
                .toList();

        model.addAttribute("results", resultsWithAnswers);
        return "my_results";
    }
}
