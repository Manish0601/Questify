package com.questify.dto;

import com.questify.model.Result;
import com.questify.model.StudentAnswer;

import java.util.List;

public record ResultWithAnswers(Result result, List<StudentAnswer> answers) {
}
