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
 * Parser for the message matcher and tag selector expression language.
 * <p>
 * {@link de.sayayi.lib.protocol.matcher.parser.MessageMatcherParser MessageMatcherParser} converts expressions like
 * {@code "warn and any-of(ui, support)"} into message matchers and tag selectors. Its nested class
 * {@link de.sayayi.lib.protocol.matcher.parser.MessageMatcherParser.Service MessageMatcherParser.Service} registers the
 * shared parser as {@link de.sayayi.lib.protocol.ProtocolMessageMatcher ProtocolMessageMatcher} service.
 * <p>
 * Expressions with syntax errors are rejected with a
 * {@link de.sayayi.lib.protocol.matcher.parser.MessageMatcherParserException MessageMatcherParserException}.
 *
 * @since 1.6.0
 */
package de.sayayi.lib.protocol.matcher.parser;
