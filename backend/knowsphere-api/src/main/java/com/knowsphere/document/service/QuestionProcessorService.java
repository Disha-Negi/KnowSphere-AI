package com.knowsphere.document.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class QuestionProcessorService {

    private static final Set<String> STOP_WORDS = Set.of(
            "what", "is", "the", "a", "an", "of", "for",
            "to", "in", "on", "at", "by", "with",
            "where", "when", "why", "how",
            "explain", "define", "tell", "me",
            "about", "does", "do", "can", "could",
            "would", "should", "and", "or",
            "are", "was", "were", "be", "this",
            "that", "these", "those", "main"
    );

    public List<String> extractKeywords(String question) {

        question = question.toLowerCase();

        question = question.replaceAll("[^a-z0-9 ]", " ");

        String[] words = question.split("\\s+");

        List<String> keywords = new ArrayList<>();

        for (String word : words) {

            if (word.isBlank()) {
                continue;
            }

            if (!STOP_WORDS.contains(word)) {
                keywords.add(word);
            }
        }

        return keywords;
    }

    public List<String> extractPhrases(String question) {

        question = question.toLowerCase();

        question = question.replaceAll("[^a-z0-9 ]", " ");

        String[] words = question.split("\\s+");

        List<String> phrases = new ArrayList<>();

        for (int i = 0; i < words.length - 1; i++) {

            String first = words[i];
            String second = words[i + 1];

            if (!STOP_WORDS.contains(first)
                    && !STOP_WORDS.contains(second)) {

                phrases.add(first + " " + second);
            }
        }

        return phrases;
    }
}