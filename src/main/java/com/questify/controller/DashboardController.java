package com.questify.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    @GetMapping("/student-dashboard")
    public String studentDashboard() {
        return "studentdashboard";
    }
}
