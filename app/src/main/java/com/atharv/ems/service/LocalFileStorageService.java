package com.atharv.ems.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;

@Service
@ConditionalOnExpression("'${app.s3.bucket:}' == ''")
public class LocalFileStorageService implements FileStorageService {
    private final Path root;
    public LocalFileStorageService(@Value("${app.upload-dir:uploads}") String uploadDir) throws IOException {
        root = Paths.get(uploadDir).toAbsolutePath().normalize(); Files.createDirectories(root);
    }
    public void store(MultipartFile file, String storageName) throws IOException {
        Path target = root.resolve(storageName).normalize(); if (!target.startsWith(root)) throw new IllegalArgumentException("Invalid storage key");
        Files.createDirectories(target.getParent());
        try (var in = file.getInputStream()) { Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING); }
    }
    public Resource load(String storageName) throws IOException {
        Path target = root.resolve(storageName).normalize(); if (!target.startsWith(root) || !Files.exists(target)) throw new NoSuchFileException(storageName);
        return new FileSystemResource(target);
    }
    public void delete(String storageName) throws IOException { Path target = root.resolve(storageName).normalize(); if (target.startsWith(root)) Files.deleteIfExists(target); }
}
