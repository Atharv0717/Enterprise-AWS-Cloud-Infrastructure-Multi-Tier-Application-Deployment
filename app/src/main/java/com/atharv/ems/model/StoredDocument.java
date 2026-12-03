package com.atharv.ems.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stored_documents")
public class StoredDocument {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private String originalName;
    @Column(nullable = false, unique = true) private String storageName;
    @Column(nullable = false) private String category;
    @Column(nullable = false) private String uploadedBy;
    @Column(nullable = false) private String contentType;
    @Column(nullable = false) private long sizeBytes;
    @Column(nullable = false) private Instant uploadedAt = Instant.now();
    public StoredDocument() {}
    public StoredDocument(String originalName, String storageName, String category, String uploadedBy, String contentType, long sizeBytes) {
        this.originalName=originalName; this.storageName=storageName; this.category=category; this.uploadedBy=uploadedBy; this.contentType=contentType; this.sizeBytes=sizeBytes; this.uploadedAt=Instant.now();
    }
    public Long getId(){return id;} public String getOriginalName(){return originalName;} public String getStorageName(){return storageName;}
    public String getCategory(){return category;} public String getUploadedBy(){return uploadedBy;} public String getContentType(){return contentType;}
    public long getSizeBytes(){return sizeBytes;} public Instant getUploadedAt(){return uploadedAt;}
}
