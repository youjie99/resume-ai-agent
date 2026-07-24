package com.resumeai.server.storage;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
@ConditionalOnProperty(name = "storage.type", havingValue = "minio")
public class MinioFileStorageService implements FileStorageService {
    private final MinioClient client;
    private final String bucket;

    public MinioFileStorageService(
            @Value("${storage.minio.endpoint:http://localhost:9000}") String endpoint,
            @Value("${storage.minio.access-key:minioadmin}") String accessKey,
            @Value("${storage.minio.secret-key:minioadmin}") String secretKey,
            @Value("${storage.minio.bucket:resume-files}") String bucket) {
        this.client = MinioClient.builder().endpoint(endpoint)
                .credentials(accessKey, secretKey).build();
        this.bucket = bucket;
        try {
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception e) {
            throw new IllegalStateException("MinIO is unavailable: " + endpoint, e);
        }
    }

    @Override
    public String put(String key, MultipartFile file) throws IOException {
        try {
            client.putObject(PutObjectArgs.builder().bucket(bucket).object(key)
                    .contentType(file.getContentType())
                    .stream(file.getInputStream(), file.getSize(), -1L).build());
            return "s3://" + bucket + "/" + key;
        } catch (Exception e) {
            throw new IOException("MinIO upload failed", e);
        }
    }

    @Override
    public void delete(String key) throws IOException {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (Exception e) {
            throw new IOException("MinIO delete failed", e);
        }
    }
}
