package com.atharv.ems.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import java.io.IOException;

@Service
@ConditionalOnProperty(name="app.s3.bucket")
public class S3FileStorageService implements FileStorageService {
    private final S3Client s3; private final String bucket;
    public S3FileStorageService(S3Client s3, @Value("${app.s3.bucket}") String bucket) { this.s3=s3; this.bucket=bucket; }
    public void store(MultipartFile file, String storageName) throws IOException {
        PutObjectRequest request = PutObjectRequest.builder().bucket(bucket).key(storageName).contentType(file.getContentType()==null?"application/octet-stream":file.getContentType()).serverSideEncryption(ServerSideEncryption.AES256).build();
        s3.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
    }
    public Resource load(String storageName) {
        ResponseBytes<GetObjectResponse> bytes = s3.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(storageName).build());
        return new ByteArrayResource(bytes.asByteArray());
    }
    public void delete(String storageName) { s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(storageName).build()); }
}
