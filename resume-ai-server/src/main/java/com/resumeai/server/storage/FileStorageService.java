package com.resumeai.server.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface FileStorageService {
    String put(String key, MultipartFile file) throws IOException;
    void delete(String key) throws IOException;
}
