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

package org.objectspace.gocfl.ocfl.lock;

import java.io.IOException;

/**
 * Modular pluggable interface for executing Redis commands.
 * <p>
 * Enables integrating {@link RedisObjectLock} with any external Redis client framework
 * (e.g., Jedis, Lettuce, Redisson, Spring Data Redis, Quarkus) or using the built-in
 * zero-dependency socket client.
 */
@FunctionalInterface
public interface RedisClientAdapter {

    /**
     * Executes a Redis command with the specified arguments.
     *
     * @param command the Redis command (e.g. "SET", "EVAL", "DEL")
     * @param args arguments for the command
     * @return the command result (e.g. String "OK", Long integer, or null)
     * @throws IOException if a communication or protocol error occurs
     */
    Object executeCommand(String command, Object... args) throws IOException;
}
