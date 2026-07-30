package com.windchill.wcadmin.foundation;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "foundation_artifact")
public class FoundationArtifact {
    @Id public String id;
    @ManyToOne @JoinColumn(name = "foundation_id") public Foundation foundation;
    public String artifactType;
    public String relativePath;
    public String filename;
    public long sizeBytes;
    public Instant modifiedAt;
}
