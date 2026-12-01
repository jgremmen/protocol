/*
 * Copyright 2026 Jeroen Gremmen
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/**
 * Provides utility classes supporting the protocol API.
 * <p>
 * {@link de.sayayi.lib.protocol.util.ParameterMap ParameterMap} stores message and protocol parameters. It inherits
 * the parameters of a parent map, so parameters set on a protocol are visible to its groups and messages unless they
 * are overridden locally.
 *
 * @since 1.6.0
 */
package de.sayayi.lib.protocol.util;
