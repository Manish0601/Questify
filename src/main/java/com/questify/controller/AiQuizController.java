package com.questify.controller;

import com.questify.dto.GeneratedQuestion;
import com.questify.model.AppUser;
import com.questify.model.Quiz;
import com.questify.security.CurrentUser;
import com.questify.service.AiGenerationException;
import com.questify.service.AiMcqService;
import com.questify.service.PdfTextExtractionService;
import com.questify.service.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * New feature (not present in the original Django app, which only allowed
 * creating quizzes through /admin): lets any logged-in user generate a quiz
 * either from a topic name or from an uploaded PDF's contents, via OpenAI.
 */
@Controller
@RequiredArgsConstructor
public class AiQuizController {

    private static final int MIN_QUESTIONS = 3;
    private static final int MAX_QUESTIONS = 25;
    private static final int DEFAULT_QUESTIONS = 5;
    private static final int MIN_TIME_LIMIT = 1;
    private static final int MAX_TIME_LIMIT = 180;

    private final AiMcqService aiMcqService;
    private final PdfTextExtractionService pdfTextExtractionService;
    private final QuizService quizService;
    private final CurrentUser currentUser;

    @GetMapping("/create-quiz")
    public String createQuizForm() {
        return "create_quiz";
    }

    @PostMapping("/create-quiz")
    public String createQuiz(@RequestParam String title,
                              @RequestParam(defaultValue = "10") Integer timeLimit,
                              @RequestParam String mode,
                              @RequestParam(required = false) String topic,
                              @RequestParam(required = false) MultipartFile pdfFile,
                              @RequestParam(defaultValue = "5") Integer questionCount,
                              Authentication authentication,
                              Model model) {

        title = title == null ? "" : title.trim();
        int count = clamp(questionCount == null ? DEFAULT_QUESTIONS : questionCount, MIN_QUESTIONS, MAX_QUESTIONS);
        int limit = clamp(timeLimit == null ? 10 : timeLimit, MIN_TIME_LIMIT, MAX_TIME_LIMIT);

        if (title.isBlank()) {
            return withError(model, "Please give the quiz a title.", title, mode, topic, count, limit);
        }
        if (title.length() > 200) {
            title = title.substring(0, 200);
        }

        try {
            List<GeneratedQuestion> generated;
            String source;

            if ("pdf".equals(mode)) {
                if (pdfFile == null || pdfFile.isEmpty()) {
                    return withError(model, "Please choose a PDF file to upload.", title, mode, topic, count, limit);
                }
                String extractedText = pdfTextExtractionService.extractText(pdfFile);
                generated = aiMcqService.generateFromDocumentText(extractedText, count);
                source = "PDF: " + pdfFile.getOriginalFilename();
            } else {
                if (topic == null || topic.isBlank()) {
                    return withError(model, "Please enter a topic name.", title, mode, topic, count, limit);
                }
                generated = aiMcqService.generateFromTopic(topic.trim(), count);
                source = "Topic: " + topic.trim();
            }

            AppUser user = currentUser.get(authentication);
            Quiz quiz = quizService.createQuizWithQuestions(title, limit, source, user, generated);

            model.addAttribute("quiz", quiz);
            return "quiz_created";

        } catch (AiGenerationException e) {
            return withError(model, e.getMessage(), title, mode, topic, count, limit);
        } catch (IOException e) {
            return withError(model, e.getMessage() != null ? e.getMessage() : "Couldn't read that PDF file.",
                    title, mode, topic, count, limit);
        }
    }

    private String withError(Model model, String error, String title, String mode, String topic, int count, int limit) {
        model.addAttribute("error", error);
        model.addAttribute("title", title);
        model.addAttribute("mode", mode);
        model.addAttribute("topic", topic);
        model.addAttribute("questionCount", count);
        model.addAttribute("timeLimit", limit);
        return "create_quiz";
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
