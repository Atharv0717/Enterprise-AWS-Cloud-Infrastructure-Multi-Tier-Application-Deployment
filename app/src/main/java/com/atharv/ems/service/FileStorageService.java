package com.atharv.ems.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

public interface FileStorageService {
    void store(MultipartFile file, String storageName) throws IOException;
    Resource load(String storageName) throws IOException;
    void delete(String storageName) throws IOException;
}
