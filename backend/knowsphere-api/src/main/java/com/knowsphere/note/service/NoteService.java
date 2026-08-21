package com.knowsphere.note.service;

import com.knowsphere.ai.service.GeminiService;
import com.knowsphere.note.dto.CreateNoteRequest;
import com.knowsphere.note.dto.NoteResponse;
import com.knowsphere.note.dto.UpdateNoteRequest;
import com.knowsphere.note.entity.Note;
import com.knowsphere.note.repository.NoteRepository;
import com.knowsphere.user.entity.User;
import com.knowsphere.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import com.knowsphere.common.exception.ResourceNotFoundException;
import com.knowsphere.common.exception.BadRequestException;
import com.knowsphere.document.dto.AskDocumentResponse;
import com.knowsphere.document.dto.AskDocumentRequest;
import com.knowsphere.ai.service.OllamaService;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final GeminiService geminiService;
    private final OllamaService ollamaService;

    public NoteService(
            NoteRepository noteRepository,
            UserRepository userRepository,
            GeminiService geminiService,
            OllamaService ollamaService) {

        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
        this.geminiService = geminiService;
        this.ollamaService = ollamaService;
    }

    // =========================================================
    // CREATE NOTE
    // =========================================================

    public NoteResponse createNote(
            String email,
            CreateNoteRequest request) {

        validateNoteRequest(
                request.getTitle(),
                request.getContent()
        );

        User user = getUserByEmail(email);

        Note note = new Note();

        note.setTitle(request.getTitle().trim());
        note.setContent(request.getContent().trim());
        note.setUser(user);

        Note savedNote = noteRepository.save(note);

        return convertToResponse(savedNote);
    }

    // =========================================================
    // GET ALL NOTES
    // =========================================================

    public List<NoteResponse> getAllNotes(String email) {

        User user = getUserByEmail(email);

        return noteRepository.findByUser(user)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // =========================================================
    // GET NOTE BY ID
    // =========================================================

    public NoteResponse getNoteById(
            String email,
            Long noteId) {

        User user = getUserByEmail(email);

        Note note = findUserNote(noteId, user);

        return convertToResponse(note);
    }

    // =========================================================
    // UPDATE NOTE
    // =========================================================

    public NoteResponse updateNote(
            String email,
            Long noteId,
            UpdateNoteRequest request) {

        validateNoteRequest(
                request.getTitle(),
                request.getContent()
        );

        User user = getUserByEmail(email);

        Note note = findUserNote(noteId, user);

        note.setTitle(request.getTitle().trim());
        note.setContent(request.getContent().trim());

        Note updatedNote = noteRepository.save(note);

        return convertToResponse(updatedNote);
    }

    // =========================================================
    // DELETE NOTE
    // =========================================================

    public void deleteNote(
            String email,
            Long noteId) {

        User user = getUserByEmail(email);

        Note note = findUserNote(noteId, user);

        noteRepository.delete(note);
    }

    // =========================================================
    // SUMMARIZE NOTE USING GEMINI
    // =========================================================

    public String summarizeNote(
            Long noteId,
            String email) {

        User user = getUserByEmail(email);

        Note note = findUserNote(noteId, user);

        return geminiService.summarizeNote(
                note.getContent()
        );
    }

    // =========================================================
    // EXPLAIN NOTE USING GEMINI
    // =========================================================

    public String explainNote(
            Long noteId,
            String email) {

        User user = getUserByEmail(email);

        Note note = findUserNote(noteId, user);

        return geminiService.explainNote(
                note.getContent()
        );
    }
    // =========================================================
// ASK QUESTION ABOUT NOTE USING OLLAMA
// =========================================================

    public AskDocumentResponse askQuestion(
            String email,
            Long noteId,
            AskDocumentRequest request) {

        User user = getUserByEmail(email);

        Note note = findUserNote(noteId, user);

        String question = request.getQuestion().trim();

        if (question.isEmpty()) {
            throw new IllegalArgumentException(
                    "Question cannot be empty"
            );
        }

        String prompt = """
            You are a helpful study assistant.

            Answer the user's question using ONLY the study note provided below.

            Study Note:
            %s

            User Question:
            %s

            Instructions:
            - Give a clear and accurate answer.
            - Keep the answer easy to understand.
            - If the answer is not present in the note, say that the information is not available in the note.
            - Do not make up information.
            """.formatted(
                note.getContent(),
                question
        );

        String answer = ollamaService.generate(prompt);

        return new AskDocumentResponse(
                question,
                answer,
                note.getTitle(),
                note.getContent()
        );
    }

    // =========================================================
    // GET USER
    // =========================================================

    private User getUserByEmail(String email) {

        if (email == null || email.isBlank()) {

            throw new BadRequestException(
                    "User email cannot be empty"
            );
        }

        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );
    }

    // =========================================================
    // FIND USER'S NOTE
    // =========================================================

    private Note findUserNote(
            Long noteId,
            User user) {

        if (noteId == null) {

            throw new BadRequestException(
                    "Note ID cannot be null"
            );
        }

        return noteRepository
                .findByIdAndUser(noteId, user)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Note not found"
                        )
                );
    }

    // =========================================================
    // VALIDATE NOTE
    // =========================================================

    private void validateNoteRequest(
            String title,
            String content) {

        if (title == null || title.isBlank()) {

            throw new BadRequestException(
                    "Note title cannot be empty"
            );
        }

        if (content == null || content.isBlank()) {

            throw new BadRequestException(
                    "Note content cannot be empty"
            );
        }
    }

    // =========================================================
    // CONVERT ENTITY → RESPONSE
    // =========================================================

    private NoteResponse convertToResponse(Note note) {

        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getContent(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }
}