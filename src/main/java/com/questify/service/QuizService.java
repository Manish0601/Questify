package com.questify.service;

import com.questify.dto.GeneratedQuestion;
import com.questify.model.AppUser;
import com.questify.model.Question;
import com.questify.model.Quiz;
import com.questify.repository.QuizRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

/**
 * Mirrors quizApp.models.generate_quiz_code(): a 6-character uppercase
 * letters+digits code, regenerated on the rare collision, plus the
 * save-time upper-casing Quiz.save() did in Django.
 */
@Service
@RequiredArgsConstructor
public class QuizService {

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final QuizRepository quizRepository;

    public String generateUniqueCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            }
            code = sb.toString();
        } while (quizRepository.existsByCode(code));
        return code;
    }

    @Transactional
    public Quiz createQuizWithQuestions(String title,
                                         int timeLimit,
                                         String source,
                                         AppUser createdBy,
                                         List<GeneratedQuestion> generatedQuestions) {
        Quiz quiz = new Quiz();
        quiz.setTitle(title);
        quiz.setCode(generateUniqueCode());
        quiz.setTimeLimit(timeLimit);
        quiz.setSource(truncate(source, 255));
        quiz.setCreatedBy(createdBy);

        for (GeneratedQuestion gq : generatedQuestions) {
            Question question = new Question();
            question.setQuiz(quiz);
            question.setQuestion(gq.getQuestion());
            question.setOption1(truncate(gq.getOption1(), 200));
            question.setOption2(truncate(gq.getOption2(), 200));
            question.setOption3(truncate(gq.getOption3(), 200));
            question.setOption4(truncate(gq.getOption4(), 200));
            question.setCorrectOption(gq.getCorrectOption());
            quiz.getQuestions().add(question);
        }

        return quizRepository.save(quiz);
    }

    /**
     * Defensive guard: the AI is instructed to keep options under 200 chars
     * (matching the DB column size), but nothing stops it from ignoring that,
     * which would otherwise blow up as a DB error at save time instead of a
     * friendly form error.
     */
    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
