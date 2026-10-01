package com.questify.controller;

import com.questify.repository.ResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class LeaderboardController {

    private final ResultRepository resultRepository;

    @GetMapping("/leaderboard")
    public String leaderboard(Model model) {
        model.addAttribute("results", resultRepository.findAllByOrderByScoreDescSubmittedAtAsc());
        return "leaderboard";
    }
}
