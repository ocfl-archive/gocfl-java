/*
 * Copyright 2026 University Library Basel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
/**
 * End-to-end integration and system test suites for OCFL 1.0, 1.1, and 2.0 specifications.
 * <p>
 * This package contains integration tests covering:
 * <ul>
 *     <li>Multi-version object lifecycle, deduplication, mutation, and extraction ({@link org.objectspace.gocfl.integration.ObjectLifecycleIntegrationTest})</li>
 *     <li>Storage root management, hierarchy discovery, and scanning ({@link org.objectspace.gocfl.integration.StorageRootIntegrationTest})</li>
 *     <li>Multi-checksum streaming and fixity verification ({@link org.objectspace.gocfl.integration.FixityAndChecksumIntegrationTest})</li>
 *     <li>Negative fault injection and corruption detection ({@link org.objectspace.gocfl.integration.ValidationFaultInjectionIntegrationTest})</li>
 *     <li>In-memory virtual filesystem lifecycle execution ({@link org.objectspace.gocfl.integration.VirtualFileSystemIntegrationTest})</li>
 *     <li>Extension SPI registration and layout hook orchestration ({@link org.objectspace.gocfl.integration.ExtensionFrameworkIntegrationTest})</li>
 *     <li>Concurrent multi-threaded workloads with Java 21 Virtual Threads ({@link org.objectspace.gocfl.integration.ConcurrentWorkloadIntegrationTest})</li>
 *     <li>Metadata extraction, history mapping, and anonymization ({@link org.objectspace.gocfl.integration.MetadataAndObfuscationIntegrationTest})</li>
 * </ul>
 */
package org.objectspace.gocfl.integration;
