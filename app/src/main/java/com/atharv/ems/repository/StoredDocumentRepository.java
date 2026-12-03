package com.atharv.ems.repository;
import com.atharv.ems.model.StoredDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StoredDocumentRepository extends JpaRepository<StoredDocument, Long> {
    List<StoredDocument> findAllByOrderByUploadedAtDesc();
    List<StoredDocument> findByCategoryIgnoreCaseOrderByUploadedAtDesc(String category);
}
