package com.teachus.backend.service;

import com.teachus.backend.config.StorageProperties;
import com.teachus.backend.exception.ApiException;
import com.teachus.backend.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AcademicFileStorageService {

    private final StorageProperties storageProperties;

    public Path resolveSafePath(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND, "File reference is missing.");
        }
        Path root = Paths.get(storageProperties.getRoot()).toAbsolutePath().normalize();
        Path resolved = root.resolve(storageKey).normalize();
        if (!resolved.startsWith(root)) {
            throw new ApiException(HttpStatus.FORBIDDEN, ErrorCode.ROLE_FORBIDDEN, "Invalid file storage path.");
        }
        return resolved;
    }

    public long writeSamplePdfIfMissing(String storageKey, String title, String subtitle, List<String> lines) {
        try {
            Path target = resolveSafePath(storageKey);
            Files.createDirectories(target.getParent());
            if (!Files.exists(target)) {
                byte[] pdfBytes = buildMinimalPdf(title, subtitle, lines);
                Files.write(target, pdfBytes);
            }
            return Files.size(target);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR,
                    "Unable to initialize study document storage.");
        }
    }

    public Resource loadAsResource(String storageKey) {
        Path path = resolveSafePath(storageKey);
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND, "Requested file was not found.");
        }
        try {
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND, "Requested file is not readable.");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, "Unable to read requested file.");
        }
    }

    /**
     * Builds a valid single-page PDF 1.4 document with standard Helvetica font.
     */
    public byte[] buildMinimalPdf(String title, String subtitle, List<String> lines) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n/F1 16 Tf\n50 760 Td\n(").append(escapePdfText(title)).append(") Tj\n");
        stream.append("/F1 11 Tf\n0 -24 Td\n(").append(escapePdfText(subtitle)).append(") Tj\n");
        stream.append("0 -18 Td\n");
        if (lines != null) {
            for (String line : lines) {
                stream.append("(").append(escapePdfText(line)).append(") Tj\n0 -16 Td\n");
            }
        }
        stream.append("ET\n");
        byte[] contentBytes = stream.toString().getBytes(StandardCharsets.US_ASCII);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeAscii(out, "%PDF-1.4\n");

        int obj1 = out.size();
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        int obj2 = out.size();
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        int obj3 = out.size();
        writeAscii(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n");

        int obj4 = out.size();
        writeAscii(out, "4 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
        out.writeBytes(contentBytes);
        writeAscii(out, "endstream\nendobj\n");

        int obj5 = out.size();
        writeAscii(out, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        int xrefStart = out.size();
        writeAscii(out, "xref\n0 6\n0000000000 65535 f \n");
        writeAscii(out, String.format("%010d 00000 n \n", obj1));
        writeAscii(out, String.format("%010d 00000 n \n", obj2));
        writeAscii(out, String.format("%010d 00000 n \n", obj3));
        writeAscii(out, String.format("%010d 00000 n \n", obj4));
        writeAscii(out, String.format("%010d 00000 n \n", obj5));
        writeAscii(out, "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + xrefStart + "\n%%EOF\n");
        return out.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.US_ASCII));
    }

    private String escapePdfText(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)")
                .replaceAll("[^\\x20-\\x7E]", " ");
    }
}
