package com.windchill.wcadmin.foundation;

import java.util.List;

public record FoundationScanResult(
    boolean successful, int artifacts, List<String> warnings, String error) {}
