package com.windchill.wcadmin.foundation;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

import com.windchill.wcadmin.audit.AuditService;
import com.windchill.wcadmin.settings.SettingsService;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class FoundationController {
    private static final String X_CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";
    private static final Set<String> DOWNLOADABLE_ARTIFACT_TYPES =
        Set.of("MANIFEST", "VALIDATION_JSON", "VALIDATION_TEXT", "SHA256", "BUILD_LOG");

    private final FoundationRepository foundationRepository;
    private final FoundationRepositoryScanner scanner;
    private final SettingsService settingsService;
    private final SafePathResolver pathResolver;
    private final AuditService auditService;

    FoundationController(FoundationRepository foundationRepository,
        FoundationRepositoryScanner scanner, SettingsService settingsService,
        SafePathResolver pathResolver, AuditService auditService) {
        this.foundationRepository = foundationRepository;
        this.scanner = scanner;
        this.settingsService = settingsService;
        this.pathResolver = pathResolver;
        this.auditService = auditService;
    }

    @GetMapping("/foundations")
    String list(@RequestParam(defaultValue = "") String query, Model model) {
        String normalizedQuery = query.toLowerCase(Locale.ROOT);
        var foundations = foundationRepository.findAll()
                              .stream()
                              .filter(foundation -> matches(foundation, normalizedQuery))
                              .toList();

        model.addAttribute("foundations", foundations);
        model.addAttribute("q", query);
        model.addAttribute("scanning", scanner.isScanning());
        return "foundations/list";
    }

    @GetMapping("/foundations/{id}")
    String detail(@PathVariable String id, Model model) {
        model.addAttribute("foundation", foundationRepository.findById(id).orElseThrow());
        return "foundations/detail";
    }

    @PostMapping("/foundations/scan")
    String scan() {
        var result = scanner.scan();
        auditService.record("REPOSITORY_SCAN", "REPOSITORY", "foundation",
            result.successful() ? "SUCCESS" : "FAILURE",
            result.successful() ? "Repository scanned" : result.error());
        return "redirect:/foundations";
    }

    @GetMapping("/artifacts/{id}")
    ResponseEntity<FileSystemResource> download(@PathVariable String id) throws Exception {
        FoundationArtifact artifact = foundationRepository.findAll()
                                          .stream()
                                          .flatMap(foundation -> foundation.artifacts.stream())
                                          .filter(candidate -> candidate.id.equals(id))
                                          .findFirst()
                                          .orElseThrow();

        if (!DOWNLOADABLE_ARTIFACT_TYPES.contains(artifact.artifactType)) {
            throw new IllegalArgumentException("Artifact type is not downloadable");
        }

        Path file = pathResolver.resolve(
            Path.of(settingsService.foundationRoot().orElseThrow()), artifact.relativePath);
        auditService.record(
            "ARTIFACT_DOWNLOADED", "ARTIFACT", id, "SUCCESS", "Approved artifact downloaded");

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(artifact.filename).build().toString())
            .header(X_CONTENT_TYPE_OPTIONS, "nosniff")
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .contentLength(Files.size(file))
            .body(new FileSystemResource(file));
    }

    private boolean matches(Foundation foundation, String normalizedQuery) {
        return normalizedQuery.isBlank()
            || foundation.boxFilename.toLowerCase(Locale.ROOT).contains(normalizedQuery)
            || foundation.databaseProvider != null
            && foundation.databaseProvider.toLowerCase(Locale.ROOT).contains(normalizedQuery);
    }
}
