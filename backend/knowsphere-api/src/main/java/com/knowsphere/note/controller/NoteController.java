package com.knowsphere.note.controller;

import com.knowsphere.common.dto.ApiResponse;
import com.knowsphere.note.dto.CreateNoteRequest;
import com.knowsphere.note.dto.NoteResponse;
import com.knowsphere.note.service.NoteService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.knowsphere.note.dto.UpdateNoteRequest;
import com.knowsphere.ai.dto.SummaryResponse;
import com.knowsphere.document.dto.AskDocumentResponse;
import com.knowsphere.document.dto.AskDocumentRequest;

import com.knowsphere.ai.dto.ExplanationResponse;

@RestController
@RequestMapping("/api/v1/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @PostMapping
    public ApiResponse<NoteResponse> createNote(
            Authentication authentication,
            @RequestBody CreateNoteRequest request) {

        NoteResponse response =
                noteService.createNote(authentication.getName(), request);

        return new ApiResponse<>(
                true,
                "Note created successfully",
                response
        );
    }
    @GetMapping
    public ApiResponse<List<NoteResponse>> getAllNotes(
            Authentication authentication) {

        List<NoteResponse> response =
                noteService.getAllNotes(authentication.getName());

        return new ApiResponse<>(
                true,
                "Notes fetched successfully",
                response
        );
    }
    @GetMapping("/{id}")
    public ApiResponse<NoteResponse> getNoteById(
            Authentication authentication,
            @PathVariable Long id) {

        NoteResponse response =
                noteService.getNoteById(authentication.getName(), id);

        return new ApiResponse<>(
                true,
                "Note fetched successfully",
                response
        );
    }
    @PutMapping("/{id}")
    public ApiResponse<NoteResponse> updateNote(
            Authentication authentication,
            @PathVariable Long id,
            @RequestBody UpdateNoteRequest request) {

        NoteResponse response =
                noteService.updateNote(authentication.getName(), id, request);

        return new ApiResponse<>(
                true,
                "Note updated successfully",
                response
        );
    }
    @DeleteMapping("/{id}")
    public ApiResponse<String> deleteNote(
            Authentication authentication,
            @PathVariable Long id) {

        noteService.deleteNote(authentication.getName(), id);

        return new ApiResponse<>(
                true,
                "Note deleted successfully",
                "The note has been deleted."
        );
    }
    @PostMapping("/{id}/summarize")
    public ApiResponse<SummaryResponse> summarizeNote(
            @PathVariable Long id,
            Authentication authentication) {

        String summary = noteService.summarizeNote(
                id,
                authentication.getName()
        );

        return new ApiResponse<>(
                true,
                "Summary generated successfully",
                new SummaryResponse(summary)
        );

    }
    @PostMapping("/{id}/explain")
    public ApiResponse<ExplanationResponse> explainNote(
            @PathVariable Long id,
            Authentication authentication) {

        String explanation = noteService.explainNote(
                id,
                authentication.getName()
        );

        return new ApiResponse<>(
                true,
                "Explanation generated successfully",
                new ExplanationResponse(explanation)
        );
    }
    @PostMapping("/{id}/ask")
    public ApiResponse<AskDocumentResponse> askQuestion(
            @PathVariable Long id,
            Authentication authentication,
            @RequestBody AskDocumentRequest request) {

        AskDocumentResponse response =
                noteService.askQuestion(
                        authentication.getName(),
                        id,
                        request
                );

        return new ApiResponse<>(
                true,
                "Question answered successfully",
                response
        );
    }
}