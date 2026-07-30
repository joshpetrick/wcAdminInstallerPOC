package com.windchill.wcadmin.foundation;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

import com.fasterxml.jackson.databind.*;
import com.windchill.wcadmin.settings.SettingsService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FileSystemFoundationScanner implements FoundationRepositoryScanner {
    final SettingsService settings;
    final FoundationRepository repo;
    final ObjectMapper json;
    final AtomicBoolean running = new AtomicBoolean();

    FileSystemFoundationScanner(SettingsService s, FoundationRepository r, ObjectMapper j) {
        settings = s;
        repo = r;
        json = j;
    }

    @Override
    public boolean isScanning() {
        return running.get();
    }

    @Override
    @Transactional
    public FoundationScanResult scan() {
        if (!running.compareAndSet(false, true))
            return new FoundationScanResult(false, 0, List.of(), "Scan already running");
        try {
            Path root = settings.foundationRoot().map(Path::of).orElseThrow(
                () -> new IllegalStateException("Foundation repository is not configured"));
            if (!Files.isDirectory(root) || !Files.isReadable(root))
                throw new IOException("Foundation repository is unavailable");
            List<Foundation> found = new ArrayList<>();
            List<String> warnings = new ArrayList<>();
            try (var paths = Files.walk(root)) {
                paths
                    .filter(p
                        -> Files.isRegularFile(p)
                            && p.getFileName().toString().toLowerCase().endsWith(".box"))
                    .forEach(box -> {
                        try {
                            found.add(read(root, box, warnings));
                        } catch (Exception e) {
                            warnings.add("Could not index " + safe(box.getFileName().toString()));
                        }
                    });
            }
            repo.deleteAll();
            repo.saveAll(found);
            return new FoundationScanResult(true, found.size(), warnings, null);
        } catch (Exception e) {
            return new FoundationScanResult(false, 0, List.of(), safe(e.getMessage()));
        } finally {
            running.set(false);
        }
    }

    Foundation read(Path root, Path box, List<String> w) throws Exception {
        Path dir = box.getParent(), manifest = dir.resolve("foundation-manifest.json"),
             report = dir.resolve("validation-report.json");
        var f = new Foundation();
        f.id = hash(root.relativize(box).toString());
        f.relativeDirectory = root.relativize(dir).toString().replace('\\', '/');
        f.boxFilename = box.getFileName().toString();
        f.boxSize = Files.size(box);
        f.updatedAt = Instant.now();
        JsonNode m = null, v = null;
        try {
            if (Files.size(manifest) > 2_097_152)
                throw new IOException();
            m = json.readTree(Files.readString(manifest));
            f.manifestJson = json.writerWithDefaultPrettyPrinter().writeValueAsString(m);
        } catch (Exception e) {
            if (Files.exists(manifest)) {
                f.status = "INVALID";
                f.metadataQuality = "INVALID";
                w.add("Invalid manifest: " + f.boxFilename);
            } else {
                f.status = "MISSING_METADATA";
                f.metadataQuality = "MISSING";
            }
        }
        try {
            if (Files.exists(report)) {
                v = json.readTree(Files.readString(report));
                f.validationJson = json.writerWithDefaultPrettyPrinter().writeValueAsString(v);
            }
        } catch (Exception e) {
            w.add("Invalid validation report: " + f.boxFilename);
        }
        if (m != null) {
            f.metadataQuality = "MANIFEST_VERIFIED";
            f.compatibilityStatus = text(m, "compatibilityStatus");
            f.osDistribution = text(m, "operatingSystem", "distribution");
            f.osVersion = text(m, "operatingSystem", "versionId");
            f.databaseProvider = text(m, "database", "provider");
            f.databaseProduct = text(m, "database", "product");
            f.databaseEdition = text(m, "database", "resolvedEdition");
            f.databaseVersion = text(m, "database", "resolvedProductVersion");
            String validation = text(m, "database", "validationStatus");
            String overall = v == null ? null : text(v, "status");
            f.status = "PASSED".equals(validation) && "PASS".equals(overall) ? "VALID" : "INVALID";
            if (v == null) {
                f.status = "WARNING";
                f.metadataQuality = "MANIFEST_VERIFIED";
            }
        }
        add(f, root, box, "BOX");
        addIf(f, root, manifest, "MANIFEST");
        addIf(f, root, report, "VALIDATION_JSON");
        addIf(f, root, dir.resolve("validation-report.txt"), "VALIDATION_TEXT");
        addIf(f, root, Path.of(box + ".sha256"), "SHA256");
        addIf(f, root, dir.resolve("build.log"), "BUILD_LOG");
        return f;
    }

    void addIf(Foundation f, Path r, Path p, String t) throws IOException {
        if (Files.isRegularFile(p))
            add(f, r, p, t);
    }

    void add(Foundation f, Path r, Path p, String t) throws IOException {
        var a = new FoundationArtifact();
        a.id = hash(r.relativize(p).toString());
        a.foundation = f;
        a.artifactType = t;
        a.relativePath = r.relativize(p).toString();
        a.filename = p.getFileName().toString();
        a.sizeBytes = Files.size(p);
        a.modifiedAt = Files.getLastModifiedTime(p).toInstant();
        f.artifacts.add(a);
    }

    String text(JsonNode n, String... p) {
        for (String x : p) n = n.path(x);
        return n.isMissingNode() || n.isNull() ? null : n.asText();
    }

    String hash(String s) {
        try {
            return java.util.HexFormat.of()
                .formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes()))
                .substring(0, 32);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    String safe(String s) {
        return s == null ? "Repository scan failed" : s.replaceAll("[\\r\\n]", " ");
    }
}
