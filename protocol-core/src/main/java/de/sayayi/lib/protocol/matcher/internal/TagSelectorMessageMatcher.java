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

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.ProtocolEntry.Message;
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.matcher.MessageMatcher.Junction;

import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.NotNull;


/**
 * Message matcher backed by a tag selector. It matches every message whose tag set is accepted by the tag selector.
 * <p>
 * Two instances are equal if the wrapped tag selectors are equal.
 *
 * @param selector  tag selector, not {@code null}
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 *
 * @see TagSelector#asMessageMatcher()
 */
@Internal
public record TagSelectorMessageMatcher(@NotNull TagSelector selector) implements Junction
{
  /** {@inheritDoc} */
  @Override
  public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message) {
    return selector.match(message.getTagNames());
  }


  /** {@inheritDoc} */
  @Override
  public boolean isTagSelector() {
    return true;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull TagSelector asTagSelector() {
    return selector;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull String toString() {
    return selector.toString();
  }
}
