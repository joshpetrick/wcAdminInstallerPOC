package com.windchill.wcadmin.foundation;

import java.time.Instant;
import java.util.*;

import jakarta.persistence.*;

@Entity
@Table(name = "foundation")
public class Foundation {
    @Id public String id;
    public String relativeDirectory;
    public String boxFilename;
    public Long boxSize;
    public String status;
    public String metadataQuality;
    public String windchillVersion;
    public String artifactVersion;
    public String osDistribution;
    public String osVersion;
    public String databaseProvider;
    public String databaseProduct;
    public String databaseEdition;
    public String databaseVersion;
    public String javaVendor;
    public String javaVersion;
    public String compatibilityStatus;
    @Column(columnDefinition = "text") public String manifestJson;
    @Column(columnDefinition = "text") public String validationJson;
    public Instant updatedAt;
    @OneToMany(mappedBy = "foundation", cascade = CascadeType.ALL, orphanRemoval = true,
        fetch = FetchType.EAGER)
    public List<FoundationArtifact> artifacts = new ArrayList<>();
}
