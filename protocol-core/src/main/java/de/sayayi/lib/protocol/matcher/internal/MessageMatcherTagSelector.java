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
package de.sayayi.lib.protocol.matcher.internal;

import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.NotNull;

import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;


/**
 * Tag selector backed by a message matcher which is a pure tag selector.
 * <p>
 * Two instances are equal if the wrapped matchers are equal. This allows tag selectors created from equal matchers to
 * be used as map keys.
 *
 * @param matcher  pure tag selector matcher, not {@code null}
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 *
 * @see MessageMatcher#asTagSelector()
 */
@Internal
public record MessageMatcherTagSelector(@NotNull MessageMatcher matcher) implements TagSelector
{
  /** {@inheritDoc} */
  @Override
  public boolean match(@NotNull Iterable<String> tagNames) {
    return matcher.matches(HIGHEST, new TagNamesMessageAdapter(tagNames));
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull MessageMatcher asMessageMatcher() {
    return matcher;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull String toString() {
    return matcher.toString();
  }
}
