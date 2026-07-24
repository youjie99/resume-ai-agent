package com.resumeai.server.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumeai.common.exception.BusinessException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class ResumeFileService {
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final boolean ocrEnabled;
    private final String ocrEndpoint;
    private final long maxFileBytes;

    public ResumeFileService(ObjectMapper objectMapper,
                              @Value("${ocr.enabled:false}") boolean ocrEnabled,
                              @Value("${ocr.endpoint:http://localhost:8000/ocr}") String ocrEndpoint,
                              @Value("${file-security.max-bytes:10485760}") long maxFileBytes) {
        this.objectMapper = objectMapper;
        this.ocrEnabled = ocrEnabled;
        this.ocrEndpoint = ocrEndpoint;
        this.maxFileBytes = maxFileBytes;
        this.restClient = RestClient.builder().build();
    }

    public String parse(MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename() == null ? "" :
                file.getOriginalFilename().toLowerCase(Locale.ROOT);
        validateFile(file, filename);
        if (filename.endsWith(".pdf")) return parsePdf(file);
        if (filename.endsWith(".docx")) return parseDocx(file);
        if (filename.endsWith(".txt") || filename.endsWith(".md")) {
            return new String(file.getBytes(), StandardCharsets.UTF_8);
        }
        if (filename.matches(".*\\.(png|jpg|jpeg|webp)$")) return parseImage(file);
        throw new BusinessException("\u4ec5\u652f\u6301 PDF\u3001Word\u3001TXT \u548c\u56fe\u7247\u683c\u5f0f");
    }

    private String parsePdf(MultipartFile file) throws IOException {
        try (var document = Loader.loadPDF(file.getBytes())) {
            String text = new PDFTextStripper().getText(document);
            return text.isBlank() ? parseImage(file) : text;
        }
    }

    private String parseDocx(MultipartFile file) throws IOException {
        ZipSecureFile.setMinInflateRatio(0.01);
        ZipSecureFile.setMaxEntrySize(20L * 1024 * 1024);
        ZipSecureFile.setMaxTextSize(10L * 1024 * 1024);
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(file.getBytes()))) {
            String paragraphs = document.getParagraphs().stream()
                    .map(p -> p.getText().trim()).filter(text -> !text.isBlank())
                    .collect(Collectors.joining("\n"));
            String tables = document.getTables().stream()
                    .flatMap(table -> table.getRows().stream())
                    .flatMap(row -> row.getTableCells().stream())
                    .map(cell -> cell.getText().trim()).filter(text -> !text.isBlank())
                    .collect(Collectors.joining(" | "));
            return paragraphs + (tables.isBlank() ? "" : "\n" + tables);
        }
    }

    private void validateFile(MultipartFile file, String filename) throws IOException {
        if (file.getSize() > maxFileBytes) {
            throw new BusinessException("\u6587\u4ef6\u5927\u5c0f\u8d85\u8fc7\u9650\u5236");
        }
        byte[] bytes = file.getBytes();
        boolean valid;
        if (filename.endsWith(".pdf")) {
            valid = startsWith(bytes, new byte[]{'%', 'P', 'D', 'F', '-'});
        } else if (filename.endsWith(".docx")) {
            valid = startsWith(bytes, new byte[]{'P', 'K', 3, 4});
        } else if (filename.endsWith(".png")) {
            valid = startsWith(bytes, new byte[]{(byte) 0x89, 'P', 'N', 'G'});
        } else if (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) {
            valid = startsWith(bytes, new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff});
        } else if (filename.endsWith(".webp")) {
            valid = bytes.length >= 12 && new String(bytes, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                    && new String(bytes, 8, 4, StandardCharsets.US_ASCII).equals("WEBP");
        } else {
            valid = filename.endsWith(".txt") || filename.endsWith(".md");
        }
        if (!valid) {
            throw new BusinessException("\u6587\u4ef6\u5185\u5bb9\u4e0e\u6269\u5c55\u540d\u4e0d\u5339\u914d");
        }
    }

    private boolean startsWith(byte[] bytes, byte[] signature) {
        if (bytes.length < signature.length) return false;
        for (int i = 0; i < signature.length; i++) {
            if (bytes[i] != signature[i]) return false;
        }
        return true;
    }

    private String parseImage(MultipartFile file) {
        if (!ocrEnabled) {
            throw new BusinessException("\u8be5\u6587\u4ef6\u9700\u8981 OCR \u8bc6\u522b\uff0c\u8bf7\u5148\u914d\u7f6e ocr.enabled=true");
        }
        try {
            ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
                @Override public String getFilename() { return file.getOriginalFilename(); }
            };
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", resource);
            String response = restClient.post().uri(ocrEndpoint)
                    .contentType(MediaType.MULTIPART_FORM_DATA).body(body)
                    .retrieve().body(String.class);
            JsonNode json = objectMapper.readTree(response);
            String text = json.path("text").asText("");
            if (text.isBlank()) throw new BusinessException("OCR \u672a\u8bc6\u522b\u5230\u6709\u6548\u6587\u672c");
            return text;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("OCR \u670d\u52a1\u4e0d\u53ef\u7528\uff0c\u8bf7\u68c0\u67e5 OCR \u670d\u52a1\u5730\u5740");
        }
    }
}
