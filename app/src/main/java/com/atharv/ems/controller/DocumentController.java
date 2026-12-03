package com.atharv.ems.controller;

import com.atharv.ems.model.StoredDocument;
import com.atharv.ems.repository.StoredDocumentRepository;
import com.atharv.ems.service.FileStorageService;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    private final StoredDocumentRepository repository; private final FileStorageService storage;
    public DocumentController(StoredDocumentRepository repository, FileStorageService storage) { this.repository=repository; this.storage=storage; }
    @GetMapping public List<StoredDocument> list(@RequestParam(required=false) String category, Authentication authentication) {
        boolean admin=isAdmin(authentication);
        return repository.findAllByOrderByUploadedAtDesc().stream()
            .filter(d -> admin || d.getUploadedBy().equalsIgnoreCase(authentication.getName()))
            .filter(d -> category==null || category.isBlank() || category.equalsIgnoreCase("all") || d.getCategory().equalsIgnoreCase(category)).toList();
    }
    @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED)
    public StoredDocument upload(@RequestParam("file") MultipartFile file, @RequestParam(defaultValue="Company document") String category,
            @RequestParam(required=false) String uploadedBy, Authentication authentication) throws IOException {
        if(file.isEmpty()) throw new IllegalArgumentException("Choose a non-empty file.");
        if(file.getSize()>25L*1024*1024) throw new IllegalArgumentException("Maximum upload size is 25 MB.");
        String original=Path.of(file.getOriginalFilename()==null?"document.bin":file.getOriginalFilename()).getFileName().toString();
        String ext=""; int dot=original.lastIndexOf('.'); if(dot>=0) ext=original.substring(dot);
        String owner=isAdmin(authentication)&&uploadedBy!=null&&!uploadedBy.isBlank()?uploadedBy.trim():authentication.getName();
        String employeeFolder = safeSegment(owner.toLowerCase(java.util.Locale.ROOT).replace("@", "_at_"));
        String categoryFolder=safeSegment(category==null||category.isBlank()?"other-documents":category.toLowerCase(java.util.Locale.ROOT));
        String storageName="employees/"+employeeFolder+"/"+categoryFolder+"/"+UUID.randomUUID()+ext;
        storage.store(file, storageName);
        try { return repository.save(new StoredDocument(original, storageName, category, owner, file.getContentType()==null?MediaType.APPLICATION_OCTET_STREAM_VALUE:file.getContentType(), file.getSize())); }
        catch(RuntimeException ex) { storage.delete(storageName); throw ex; }
    }
    @GetMapping("/{id}/download") public ResponseEntity<org.springframework.core.io.Resource> download(@PathVariable Long id, Authentication authentication) throws IOException {
        StoredDocument doc=repository.findById(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND));
        if(!isAdmin(authentication)&&!doc.getUploadedBy().equalsIgnoreCase(authentication.getName())) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN,"You can only download your own documents.");
        org.springframework.core.io.Resource resource;
        try { resource=storage.load(doc.getStorageName()); } catch(Exception ex) { throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND,"File not found in storage."); }
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(doc.getContentType())).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(doc.getOriginalName()).build().toString()).body(resource);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id, Authentication authentication) throws IOException {
        if(!isAdmin(authentication)) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN,"Administrator access required.");
        StoredDocument doc=repository.findById(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND));
        storage.delete(doc.getStorageName()); repository.delete(doc);
    }
    private String safeSegment(String value) {
        String cleaned=value==null?"other-documents":value.trim().replaceAll("[^a-zA-Z0-9._-]+","-").replaceAll("^-+|-+$","");
        return cleaned.isBlank()?"other-documents":cleaned.substring(0,Math.min(cleaned.length(),80));
    }
    private boolean isAdmin(Authentication authentication) { return authentication!=null && authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch("ROLE_ADMIN"::equals); }
}
