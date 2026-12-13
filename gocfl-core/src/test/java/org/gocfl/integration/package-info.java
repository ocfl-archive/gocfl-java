/**
 * End-to-end integration and system test suites for OCFL 1.0, 1.1, and 2.0 specifications.
 * <p>
 * This package contains integration tests covering:
 * <ul>
 *     <li>Multi-version object lifecycle, deduplication, mutation, and extraction ({@link org.gocfl.integration.ObjectLifecycleIntegrationTest})</li>
 *     <li>Storage root management, hierarchy discovery, and scanning ({@link org.gocfl.integration.StorageRootIntegrationTest})</li>
 *     <li>Multi-checksum streaming and fixity verification ({@link org.gocfl.integration.FixityAndChecksumIntegrationTest})</li>
 *     <li>Negative fault injection and corruption detection ({@link org.gocfl.integration.ValidationFaultInjectionIntegrationTest})</li>
 *     <li>In-memory virtual filesystem lifecycle execution ({@link org.gocfl.integration.VirtualFileSystemIntegrationTest})</li>
 *     <li>Extension SPI registration and layout hook orchestration ({@link org.gocfl.integration.ExtensionFrameworkIntegrationTest})</li>
 *     <li>Concurrent multi-threaded workloads with Java 21 Virtual Threads ({@link org.gocfl.integration.ConcurrentWorkloadIntegrationTest})</li>
 *     <li>Metadata extraction, history mapping, and anonymization ({@link org.gocfl.integration.MetadataAndObfuscationIntegrationTest})</li>
 * </ul>
 */
package org.gocfl.integration;
