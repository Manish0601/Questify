package com.questify.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.questify.config.OpenAiProperties;
import com.questify.dto.GeneratedQuestion;
import com.questify.dto.GeneratedQuizResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The AI piece requested on top of the Django port: generate a set of MCQs
 * either from a plain topic name, or from text extracted out of an uploaded
 * PDF. Both paths funnel through the same OpenAI call and the same strict
 * JSON contract, so AiQuizController doesn't need to know which source was used.
 */
@Service
public class AiMcqService {

    private final OpenAiProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public AiMcqService(OpenAiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.create();
    }

    public List<GeneratedQuestion> generateFromTopic(String topic, int count) {
        String prompt = """
                Generate %d multiple choice questions for a quiz on the topic: "%s".
                Cover a range of sub-topics and difficulty levels within this subject.
                """.formatted(count, topic);
        return generate(prompt, count);
    }

    public List<GeneratedQuestion> generateFromDocumentText(String extractedText, int count) {
        String prompt = """
                Generate %d multiple choice questions strictly based on the study material below.
                Every question must be answerable from the material itself.

                --- STUDY MATERIAL START ---
                %s
                --- STUDY MATERIAL END ---
                """.formatted(count, extractedText);
        return generate(prompt, count);
    }

    private List<GeneratedQuestion> generate(String taskPrompt, int expectedCount) {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new AiGenerationException(
                    "AI question generation isn't configured yet - set the OPENAI_API_KEY environment variable.");
        }

        String systemPrompt = """
                You are an expert quiz author. You output ONLY valid JSON, with no markdown
                fences and no commentary. The JSON must match this exact shape:
                {
                  "questions": [
                    {
                      "question": "string",
                      "option1": "string",
                      "option2": "string",
                      "option3": "string",
                      "option4": "string",
                      "correctOption": "option1" // must be exactly one of option1, option2, option3, option4
                    }
                  ]
                }
                Rules:
                - Produce exactly the number of questions requested.
                - Exactly one correct option per question.
                - The four options for a question must all be distinct.
                - Keep each question and option concise (under 200 characters).
                - Do not number the questions yourself.
                """;

        Map<String, Object> requestBody = Map.of(
                "model", properties.getModel(),
                "temperature", 0.7,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", taskPrompt)
                )
        );

        String rawContent;
        try {
            Map<String, Object> response = restClient.post()
                    .uri(properties.getBaseUrl() + "/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);

            rawContent = extractMessageContent(response);
        } catch (RestClientException e) {
            throw new AiGenerationException("Couldn't reach the AI service. Please try again in a moment.", e);
        }

        GeneratedQuizResponse parsed;
        try {
            parsed = objectMapper.readValue(rawContent, GeneratedQuizResponse.class);
        } catch (Exception e) {
            throw new AiGenerationException("The AI response couldn't be understood. Please try again.", e);
        }

        if (parsed.getQuestions() == null || parsed.getQuestions().isEmpty()) {
            throw new AiGenerationException("The AI didn't return any questions. Please try again.");
        }

        List<GeneratedQuestion> valid = new ArrayList<>();
        for (GeneratedQuestion q : parsed.getQuestions()) {
            if (q.isValid()) {
                valid.add(q);
            }
        }

        if (valid.isEmpty()) {
            throw new AiGenerationException("The AI response didn't contain any usable questions. Please try again.");
        }

        return valid.size() > expectedCount ? valid.subList(0, expectedCount) : valid;
    }

    @SuppressWarnings("unchecked")
    private String extractMessageContent(Map<String, Object> response) {
        if (response == null) {
            throw new AiGenerationException("Empty response from the AI service.");
        }
        List<Object> choices = (List<Object>) response.get("choices");
        if (choices == null || choices.isEmpty()) {
            throw new AiGenerationException("The AI service returned no choices.");
        }
        Map<String, Object> firstChoice = (Map<String, Object>) choices.get(0);
        Map<String, Object> message = (Map<String, Object>) firstChoice.get("message");
        Object content = message == null ? null : message.get("content");
        if (content == null) {
            throw new AiGenerationException("The AI service returned an empty message.");
        }
        return content.toString();
    }
}
