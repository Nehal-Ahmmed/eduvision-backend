package com.academicproject.eduvisionbackend.controller;

import com.academicproject.eduvisionbackend.dto.ProfileDto;
import com.academicproject.eduvisionbackend.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService userProfileService;

    @GetMapping
    public ResponseEntity<?> getProfile(Authentication authentication) {
        try {
            String email = authentication.getName();
            return ResponseEntity.ok(userProfileService.getProfile(email));
        } catch (Exception e) {
            try {
                java.io.StringWriter sw = new java.io.StringWriter();
                java.io.PrintWriter pw = new java.io.PrintWriter(sw);
                e.printStackTrace(pw);
                java.nio.file.Files.writeString(
                    java.nio.file.Paths.get("error.log"),
                    sw.toString()
                );
            } catch (Exception ex) {
                // Ignore
            }
            throw e;
        }
    }

    @PutMapping
    public ResponseEntity<ProfileDto> updateProfile(Authentication authentication, @RequestBody ProfileDto profileDto) {
        String email = authentication.getName();
        return ResponseEntity.ok(userProfileService.updateProfile(email, profileDto));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(Authentication authentication, @RequestBody Map<String, String> request) {
        return ResponseEntity.badRequest().body(Collections.singletonMap("message", 
                "Password updates are managed directly through Supabase Auth. Please use the reset password functionality in the UI."));
    }

    @PostMapping("/upload-image")
    public ResponseEntity<Map<String, String>> uploadProfileImage(Authentication authentication, @RequestParam("file") MultipartFile file) {
        String email = authentication.getName();
        String fileUrl = userProfileService.uploadProfileImage(email, file);
        return ResponseEntity.ok(Collections.singletonMap("fileUrl", fileUrl));
    }

    @PostMapping("/upload-transcript")
    public ResponseEntity<Map<String, String>> uploadTranscriptPdf(Authentication authentication, @RequestParam("file") MultipartFile file) {
        String email = authentication.getName();
        String fileUrl = userProfileService.uploadTranscriptPdf(email, file);
        return ResponseEntity.ok(Collections.singletonMap("fileUrl", fileUrl));
    }

    @PostMapping("/upload-certificate")
    public ResponseEntity<Map<String, String>> uploadCertificateImage(@RequestParam("file") MultipartFile file) {
        String fileUrl = userProfileService.uploadCertificateImage(file);
        return ResponseEntity.ok(Collections.singletonMap("fileUrl", fileUrl));
    }

    @GetMapping("/images/{filename:.+}")
    public ResponseEntity<Resource> serveFile(@PathVariable String filename) {
        try {
            Path file = Paths.get("uploads").resolve(filename);
            Resource resource = new UrlResource(file.toUri());

            if (resource.exists() || resource.isReadable()) {
                String contentType = null;
                try {
                    contentType = Files.probeContentType(file);
                } catch (IOException e) {
                    // Ignore and fallback
                }
                if (contentType == null) {
                    contentType = "application/octet-stream";
                }

                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                        .contentType(MediaType.parseMediaType(contentType))
                        .body(resource);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (MalformedURLException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}
