package com.questify.dto;

import java.util.List;

/** { "questions": [ {...}, {...}, ... ] } - the shape we force the model to return. */
public class GeneratedQuizResponse {

    private List<GeneratedQuestion> questions;

    public List<GeneratedQuestion> getQuestions() { return questions; }
    public void setQuestions(List<GeneratedQuestion> questions) { this.questions = questions; }
}
