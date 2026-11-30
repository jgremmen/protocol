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
package de.sayayi.lib.protocol;

import de.sayayi.lib.protocol.ProtocolIterator.DepthEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupEndEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolEnd;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolStart;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;


/**
 * Assertions for entries returned by a {@link ProtocolIterator}.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
final class ProtocolIteratorAssertions
{
  private ProtocolIteratorAssertions() {
  }


  /**
   * Asserts that {@code entry} is a message entry with the given position, message text and level.
   */
  static void assertMessageEntry(DepthEntry<String> entry, int depth, boolean first, boolean last,
                                 @NotNull String message, @NotNull Level level)
  {
    final var messageEntry = assertInstanceOf(MessageEntry.class, entry);

    assertAll(
        () -> assertEquals(depth, messageEntry.getDepth(), "depth"),
        () -> assertEquals(first, messageEntry.isFirst(), "first"),
        () -> assertEquals(last, messageEntry.isLast(), "last"),
        () -> assertEquals(message, messageEntry.getMessage(), "message"),
        () -> assertEquals(level, messageEntry.getLevel(), "level"));
  }


  /**
   * Asserts that {@code entry} is a group start entry with the given position, group message text and number of
   * messages.
   */
  static void assertGroupStartEntry(DepthEntry<String> entry, int depth, boolean first, boolean last,
                                    @NotNull String groupMessage, int messageCount)
  {
    final var groupStartEntry = assertInstanceOf(GroupStartEntry.class, entry);

    assertAll(
        () -> assertEquals(depth, groupStartEntry.getDepth(), "depth"),
        () -> assertEquals(first, groupStartEntry.isFirst(), "first"),
        () -> assertEquals(last, groupStartEntry.isLast(), "last"),
        () -> assertEquals(groupMessage, groupStartEntry.getGroupMessage().getMessage(), "group message"),
        () -> assertEquals(messageCount, groupStartEntry.getMessageCount(), "message count"));
  }


  /**
   * Asserts that the remaining entries of {@code iterator} have exactly the given types, in the given order.
   */
  @SafeVarargs
  @SuppressWarnings("rawtypes")
  static void assertEntryTypes(@NotNull ProtocolIterator<String> iterator,
                               @NotNull Class<? extends DepthEntry>... expectedTypes)
  {
    final var actualTypes = new ArrayList<Class<?>>();

    iterator.forEachRemaining(entry -> actualTypes.add(switch(entry) {
      case ProtocolStart<String> ignored -> ProtocolStart.class;
      case ProtocolEnd<String> ignored -> ProtocolEnd.class;
      case GroupStartEntry<String> ignored -> GroupStartEntry.class;
      case GroupEndEntry<String> ignored -> GroupEndEntry.class;
      case MessageEntry<String> ignored -> MessageEntry.class;
    }));

    assertEquals(List.of(expectedTypes), actualTypes);
  }
}
