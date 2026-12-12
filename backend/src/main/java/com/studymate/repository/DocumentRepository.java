package com.studymate.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.studymate.model.StudyDocument;

public interface DocumentRepository extends JpaRepository<StudyDocument, String> {

    List<StudyDocument> findAllByOrderByUploadedAtDesc();
}
