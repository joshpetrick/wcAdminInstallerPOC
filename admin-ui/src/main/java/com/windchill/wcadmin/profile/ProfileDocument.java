package com.windchill.wcadmin.profile;

import java.nio.file.Path;
import java.time.Instant;

import com.fasterxml.jackson.databind.node.ObjectNode;

public record ProfileDocument(String profileId, String filename, ObjectNode json, Instant modified,
    long size, boolean valid, String message) {}
