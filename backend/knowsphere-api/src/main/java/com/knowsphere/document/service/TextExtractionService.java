package com.knowsphere.document.service;

import com.knowsphere.common.exception.DocumentProcessingException;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;

@Service
public class TextExtractionService {

    private final Tika tika = new Tika();

    public String extractText(String filePath) {

        try {

            File file = new File(filePath);

            if (!file.exists() || !file.isFile()) {
                throw new DocumentProcessingException(
                        "Document file could not be found."
                );
            }

            String text = tika.parseToString(file);

            if (text == null || text.isBlank()) {
                throw new DocumentProcessingException(
                        "The PDF does not contain readable text."
                );
            }

            return text.trim();

        } catch (DocumentProcessingException e) {

            throw e;

        } catch (IOException | TikaException e) {

            throw new DocumentProcessingException(
                    "Failed to extract text from document.",
                    e
            );
        }
    }
}