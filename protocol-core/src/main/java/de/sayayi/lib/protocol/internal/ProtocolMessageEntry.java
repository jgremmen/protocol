/*
 * Copyright 2019 Jeroen Gremmen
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
package de.sayayi.lib.protocol.internal;

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory.MessageProcessor.MessageWithId;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import de.sayayi.lib.protocol.util.ParameterMap;

import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Map.Entry;
import java.util.Set;
import java.util.TreeSet;

import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;
import static java.util.Collections.unmodifiableSet;
import static java.util.stream.Collectors.joining;


/**
 * Stores a single protocol message entry with its level, tags, throwable, and parameters. This is the concrete
 * representation of a message as it is added to a protocol or protocol group.
 *
 * @param <M>  internal message object type
 *
 * @author Jeroen Gremmen
 * @since 0.1.0
 */
@Internal
final class ProtocolMessageEntry<M> extends AbstractGenericMessage<M> implements InternalProtocolEntry.Message<M>
{
  /** Protocol or protocol group containing this message. */
  private final @NotNull Protocol<M> protocol;

  /** Level of this message. */
  private final @NotNull Level level;

  /** Unmodifiable, sorted set of tag names, including propagated tags. */
  private final @NotNull Set<String> tagNames;

  /** Throwable associated with this message, or {@code null} if there is none. */
  private final Throwable throwable;


  /**
   * Creates a new protocol message entry.
   *
   * @param protocol            protocol that contains this message, not {@code null}
   * @param level               severity level of the message, not {@code null}
   * @param tagNames            tag names associated with this message, not {@code null}
   * @param throwable           throwable associated with this message, or {@code null}
   * @param messageWithId       message with its identifier, not {@code null}
   * @param parentParameterMap  parent parameter map to inherit from, not {@code null}
   */
  ProtocolMessageEntry(@NotNull Protocol<M> protocol, @NotNull Level level,
                       @NotNull Set<String> tagNames, Throwable throwable,
                       @NotNull MessageWithId<M> messageWithId,
                       @NotNull ParameterMap parentParameterMap)
  {
    super(messageWithId, parentParameterMap);

    this.protocol = protocol;
    this.level = level;
    this.tagNames = unmodifiableSet(new TreeSet<>(tagNames));
    this.throwable = throwable;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Protocol<M> getProtocol() {
    return protocol;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Level getLevel() {
    return level;
  }


  /** {@inheritDoc} */
  @Override
  @Unmodifiable
  public @NotNull Set<String> getTagNames() {
    return tagNames;
  }


  /** {@inheritDoc} */
  @Override
  public Throwable getThrowable() {
    return throwable;
  }


  /** {@inheritDoc} */
  @Override
  public boolean hasTag(@NotNull String tagName) {
    return tagNames.contains(tagName);
  }


  /** {@inheritDoc} */
  @Override
  public boolean matches0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher, boolean messageOnly) {
    return matcher.matches(levelLimit, this);
  }


  /** {@inheritDoc} */
  @Override
  public boolean matches(@NotNull MessageMatcher matcher) {
    return matches0(HIGHEST, matcher, true);
  }


  /** {@inheritDoc} */
  @Override
  public int getVisibleEntryCount0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher) {
    return matches0(levelLimit, matcher, false) ? 1 : 0;
  }


  /** {@inheritDoc} */
  @Override
  public int getParentLevelEntryCount0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher) {
    return getVisibleEntryCount0(levelLimit, matcher);
  }


  /** {@inheritDoc} */
  @Override
  public int getVisibleEntryCount(@NotNull MessageMatcher matcher) {
    return getVisibleEntryCount0(HIGHEST, matcher);
  }


  /** {@inheritDoc} */
  @Override
  public String toString()
  {
    final var s = new StringBuilder("Message(level=").append(level).append(",tags={")
        .append(String.join(",", tagNames)).append("},id=").append(getMessageId())
        .append(",message=").append(getMessage());

    if (!parameterMap.isEmpty())
    {
      s.append(parameterMap.stream().map(Entry::toString).collect(
          joining(",", ",params={", "}")));
    }

    return s.append(')').toString();
  }
}
