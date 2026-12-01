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
 * Internal message matcher implementations, used by
 * {@link de.sayayi.lib.protocol.matcher.MessageMatcher MessageMatcher} and
 * {@link de.sayayi.lib.protocol.matcher.MessageMatchers MessageMatchers}. Classes in this package are not part of the
 * public API and may change without notice between releases.
 * <p>
 * The package is only exported to the message matcher parser module ({@code de.sayayi.lib.protocol.message.matcher}),
 * which creates the same matcher instances as the programmatic API. Applications create matchers with
 * {@link de.sayayi.lib.protocol.matcher.MessageMatchers MessageMatchers} or the matcher expression language instead.
 * <p>
 * The package contains:
 * <ul>
 *   <li>{@code BooleanMatcher}: the constant matchers {@code any} and {@code none}</li>
 *   <li>{@code LevelMatcher}: matches messages with a minimum level</li>
 *   <li>{@code Conjunction}, {@code Disjunction} and {@code Negation}: logical combinations of matchers</li>
 *   <li>{@code JunctionAdapter}: exposes any matcher as a junction</li>
 *   <li>{@code TagSelectorMessageMatcher} and {@code MessageMatcherTagSelector}: conversions between tag selectors
 *       and message matchers</li>
 *   <li>{@code TagNamesMessageAdapter}: presents a set of tag names as a message, for evaluating tag selectors</li>
 * </ul>
 *
 * @since 1.6.0
 */
package de.sayayi.lib.protocol.matcher.internal;
