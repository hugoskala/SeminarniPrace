package cz.vse.zachrana.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import cz.vse.zachrana.engine.TextNormalizer;

import java.util.List;

/** Hádanka s textem otázky a seznamem uznávaných odpovědí. */
public class Riddle {

    private final String id;
    private final String question;
    private final List<String> answers;

    @JsonCreator
    public Riddle(
            @JsonProperty("id") String id,
            @JsonProperty("question") String question,
            @JsonProperty("answers") List<String> answers
    ) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Identifikátor hádanky nesmí být prázdný.");
        }
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("Text hádanky nesmí být prázdný.");
        }
        this.id = id;
        this.question = question;
        this.answers = answers != null ? List.copyOf(answers) : List.of();
    }

    public String getId() {
        return id;
    }

    public String getQuestion() {
        return question;
    }

    public List<String> getAnswers() {
        return answers;
    }

    public boolean matchesAnswer(String input) {
        String normalized = normalizeAnswer(input);
        if (normalized.isEmpty()) {
            return false;
        }
        return answers.stream()
                .map(Riddle::normalizeAnswer)
                .anyMatch(normalized::equals);
    }

    private static String normalizeAnswer(String text) {
        String norm = TextNormalizer.normalize(text);
        return norm.replaceAll("[.!?,;:\"'„“]+$", "").trim();
    }
}
