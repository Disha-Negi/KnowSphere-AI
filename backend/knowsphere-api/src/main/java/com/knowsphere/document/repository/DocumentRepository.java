package com.knowsphere.document.repository;

import com.knowsphere.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByUserId(Long userId);

    Optional<Document> findByFileNameAndUserId(String fileName, Long userId);
}