package com.knowsphere.document.service;

import com.knowsphere.common.exception.BadRequestException;
import com.knowsphere.document.entity.Document;
import com.knowsphere.document.entity.DocumentChunk;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class DocumentChunkingService {

    private static final int CHUNK_SIZE = 1500;
    private static final int CHUNK_OVERLAP = 300;

    /**
     * Splits document text into overlapping chunks.
     */
    public List<DocumentChunk> createChunks(
            Document document,
            String text) {

        if (document == null) {
            throw new BadRequestException(
                    "Document cannot be null"
            );
        }

        if (text == null || text.isBlank()) {
            throw new BadRequestException(
                    "Document text cannot be empty"
            );
        }

        List<DocumentChunk> chunks =
                new ArrayList<>();

        int textLength = text.length();

        int start = 0;
        int chunkIndex = 0;

        while (start < textLength) {

            int end =
                    Math.min(
                            start + CHUNK_SIZE,
                            textLength
                    );

            String chunkText =
                    text.substring(start, end).trim();

            if (!chunkText.isBlank()) {

                DocumentChunk chunk =
                        new DocumentChunk(
                                document,
                                chunkIndex,
                                chunkText
                        );

                chunks.add(chunk);

                chunkIndex++;
            }

            /*
             * Move forward while keeping some
             * content from the previous chunk.
             */
            if (end >= textLength) {
                break;
            }

            start =
                    end - CHUNK_OVERLAP;
        }

        return chunks;
    }
}