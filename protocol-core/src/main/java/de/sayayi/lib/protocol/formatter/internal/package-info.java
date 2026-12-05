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
 * Internal support for the protocol formatters. Classes in this package are not part of the public API and may change
 * without notice between releases.
 * <p>
 * The package is only exported to the HTML formatter module ({@code de.sayayi.lib.protocol.html}), so that the JSON
 * and HTML formatters represent levels by the same rules.
 * <p>
 * The package contains:
 * <ul>
 *   <li>{@code LevelNames}: derives the names of levels</li>
 * </ul>
 *
 * @since 1.7.0
 */
package de.sayayi.lib.protocol.formatter.internal;
