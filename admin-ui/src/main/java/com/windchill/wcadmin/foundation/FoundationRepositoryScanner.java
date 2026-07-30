package com.windchill.wcadmin.foundation;

/**
 * Scans the configured foundation repository and exposes whether a scan is currently running.
 */
public interface FoundationRepositoryScanner {
    FoundationScanResult scan();

    boolean isScanning();
}
