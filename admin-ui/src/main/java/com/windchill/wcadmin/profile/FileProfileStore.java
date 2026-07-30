package com.windchill.wcadmin.profile;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.windchill.wcadmin.audit.AuditService;
import com.windchill.wcadmin.settings.SettingsService;

import org.springframework.stereotype.Service;

@Service
public class FileProfileStore implements ProfileStore {
    final SettingsService settings;
    final ObjectMapper mapper;
    final ProfileValidator validator;
    final AuditService audit;

    FileProfileStore(SettingsService s, ObjectMapper m, ProfileValidator v, AuditService a) {
        settings = s;
        mapper = m;
        validator = v;
        audit = a;
    }

    Path root() {
        Path p =
            Path.of(settings.profileRoot().orElseThrow(
                        () -> new IllegalStateException("Profile repository is not configured")))
                .toAbsolutePath()
                .normalize();
        try {
            Files.createDirectories(p);
        } catch (IOException e) {
            throw new IllegalStateException("Profile repository is unavailable");
        }
        return p;
    }

    public List<ProfileDocument> findAll() {
        try (var s = Files.list(root())) {
            return s.filter(p -> p.getFileName().toString().endsWith(".json"))
                .map(this::readSafe)
                .sorted(Comparator.comparing(ProfileDocument::profileId))
                .toList();
        } catch (IOException e) {
            throw new IllegalStateException("Profile repository is unavailable");
        }
    }

    public Optional<ProfileDocument> findById(String id) {
        safeId(id);
        return findAll().stream().filter(p -> p.profileId().equals(id)).findFirst();
    }

    public ProfileDocument create(ProfileDraft d) {
        safeId(d.getProfileId());
        if (findById(d.getProfileId()).isPresent())
            throw new IllegalArgumentException("Profile ID already exists");
        ObjectNode n = build(d, null);
        return write(n, d.getProfileId() + ".json", null, "PROFILE_CREATED");
    }

    public ProfileDocument update(String id, ProfileDraft d, long expected) {
        var old = findById(id).orElseThrow();
        if (old.modified().toEpochMilli() != expected)
            throw new org.springframework.dao.OptimisticLockingFailureException("stale");
        ObjectNode n = build(d, old.json().deepCopy());
        return write(n, old.filename(), old, "PROFILE_UPDATED");
    }

    public ProfileDocument duplicate(String id, String newId) {
        safeId(newId);
        var old = findById(id).orElseThrow();
        if (findById(newId).isPresent())
            throw new IllegalArgumentException("Profile ID already exists");
        var n = old.json().deepCopy();
        n.put("profileId", newId);
        n.put("displayName", n.path("displayName").asText() + " (Copy)");
        return write(n, newId + ".json", null, "PROFILE_DUPLICATED");
    }

    public void archive(String id) {
        var p = findById(id).orElseThrow();
        try {
            Path archive = root().resolve("archive");
            Files.createDirectories(archive);
            Files.move(root().resolve(p.filename()), archive.resolve(p.filename()),
                StandardCopyOption.ATOMIC_MOVE);
            audit.record("PROFILE_ARCHIVED", "PROFILE", id, "SUCCESS", "Profile archived");
        } catch (IOException e) {
            throw new IllegalStateException("Profile could not be archived");
        }
    }

    ObjectNode build(ProfileDraft d, ObjectNode n) {
        if (n == null)
            n = mapper.createObjectNode();
        n.put("profileId", d.getProfileId());
        n.put("displayName", d.getDisplayName());
        n.put("windchillVersion", d.getWindchillVersion());
        n.put("compatibilityStatus", "POC_NOT_CERTIFIED");
        n.put("provider", "virtualbox");
        n.put("artifactVersion", d.getArtifactVersion());
        var os = n.withObject("/baseOperatingSystem");
        os.put("distribution", "AlmaLinux");
        os.put("majorVersion", d.getOsMajor());
        os.put("minimumMinorVersion", d.getMinimumMinorVersion());
        os.put("allowLaterMinorVersions", true);
        os.putIfAbsent("vagrantBox", new TextNode("almalinux/" + d.getOsMajor()));
        os.putIfAbsent("vagrantBoxVersion", new TextNode(""));
        var vm = n.withObject("/vm");
        vm.putIfAbsent("name", new TextNode(d.getProfileId() + "-build"));
        vm.putIfAbsent("hostname",
            new TextNode(d.getProfileId().substring(0, Math.min(50, d.getProfileId().length()))));
        vm.put("cpus", d.getCpus());
        vm.put("memoryMb", d.getMemoryMb());
        vm.put("primaryDiskGb", d.getDiskGb());
        vm.putIfAbsent("headless", BooleanNode.TRUE);
        var j = n.withObject("/java");
        j.put("vendor", "Amazon Corretto");
        j.put("majorVersion", d.getJavaMajor());
        j.putIfAbsent("installationDirectory", new TextNode("/opt/java"));
        j.putIfAbsent("javaHomeSymlink", new TextNode("/opt/java/current"));
        j.putIfAbsent("downloadAutomatically", BooleanNode.TRUE);
        var db = n.withObject("/database");
        db.put("provider", "SQLSERVER");
        db.put("profileId", "sqlserver-" + d.getSqlMajor() + "-developer-linux");
        db.remove("oracle");
        var s = db.withObject("/sqlServer");
        s.put("majorVersion", d.getSqlMajor());
        s.put("edition", "Developer");
        s.put("installationSource", "MICROSOFT_PACKAGE_REPOSITORY");
        s.put("repositoryPlatform", "rhel");
        s.put("repositoryMajorVersion", Integer.parseInt(d.getOsMajor()));
        s.putIfAbsent("packageVersionPolicy", new TextNode("LATEST_AVAILABLE"));
        s.putIfAbsent("pinnedPackageVersion", new TextNode(""));
        s.put("minimumProductVersion",
            d.getSqlMajor().equals("2022") ? "16.0.4100.1" : "15.0.4003.23");
        s.put("port", 1433);
        s.putIfAbsent("enableAgent", BooleanNode.TRUE);
        s.putIfAbsent("enableContainedDatabaseAuthentication", BooleanNode.TRUE);
        s.put("createWindchillDatabase", false);
        s.put("maxMemoryMb", d.getMaxMemoryMb());
        s.putIfAbsent("dataDirectory", new TextNode("/var/opt/mssql/data"));
        s.putIfAbsent("logDirectory", new TextNode("/var/opt/mssql/log"));
        s.putIfAbsent("backupDirectory", new TextNode("/var/opt/mssql/backup"));
        if (!n.has("paths")) {
            var p = n.putObject("paths");
            for (String k : List.of("defaultHostRoot", "mediaDirectory", "cacheDirectory",
                     "buildDirectory", "outputDirectory", "mockRepositoryDirectory"))
                p.put(k, "C:\\WindchillFoundationPOC");
        }
        return n;
    }

    ProfileDocument write(ObjectNode n, String filename, ProfileDocument old, String action) {
        var errors = validator.validate(n);
        if (!errors.isEmpty())
            throw new IllegalArgumentException(String.join("; ", errors));
        try {
            Path target = root().resolve(filename).normalize();
            if (!target.startsWith(root()))
                throw new IllegalArgumentException("Unsafe filename");
            Path tmp = Files.createTempFile(root(), ".profile-", ".tmp");
            mapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), n);
            try {
                Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            audit.record(
                action, "PROFILE", n.path("profileId").asText(), "SUCCESS", "Profile saved");
            return read(target);
        } catch (IOException e) {
            throw new IllegalStateException("Profile could not be saved");
        }
    }

    ProfileDocument readSafe(Path p) {
        try {
            return read(p);
        } catch (Exception e) {
            return new ProfileDocument(p.getFileName().toString(), p.getFileName().toString(),
                mapper.createObjectNode(), Instant.EPOCH, 0, false, "Malformed JSON");
        }
    }

    ProfileDocument read(Path p) throws IOException {
        if (Files.size(p) > 2_097_152)
            throw new IOException("too large");
        JsonNode raw = mapper.readTree(p.toFile());
        if (!(raw instanceof ObjectNode n))
            throw new IOException("object required");
        var e = validator.validate(n);
        return new ProfileDocument(n.path("profileId").asText(p.getFileName().toString()),
            p.getFileName().toString(), n, Files.getLastModifiedTime(p).toInstant(), Files.size(p),
            e.isEmpty(), String.join("; ", e));
    }

    void safeId(String id) {
        if (id == null || !id.matches("[a-z0-9][a-z0-9.-]{2,149}"))
            throw new IllegalArgumentException("Unsafe profile ID");
    }
}
