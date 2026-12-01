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
package de.sayayi.lib.protocol;

import de.sayayi.lib.protocol.ProtocolIterator.DepthEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupEndEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolEnd;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolStart;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN_ON_SINGLE_ENTRY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ALWAYS;
import static de.sayayi.lib.protocol.ProtocolIteratorAssertions.assertEntryTypes;
import static de.sayayi.lib.protocol.ProtocolIteratorAssertions.assertGroupStartEntry;
import static de.sayayi.lib.protocol.ProtocolIteratorAssertions.assertMessageEntry;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;


/**
 * Tests the protocol iterator: the entry sequence for messages and nested groups, the depth, first and last markers and
 * message counts of the entries, and the flattening of groups depending on their visibility.
 *
 * @author Jeroen Gremmen
 * @since 0.1.0
 */
@DisplayName("Protocol iterator")
class ProtocolIteratorTest
{
  @Test
  @DisplayName("Entries of nested groups report their depth, first/last position and message count")
  void depthAndPosition()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();

    ProtocolGroup<String> grp1, grp2;

    protocol.debug().message("d0,msg1");

    grp1 = protocol.createGroup().setGroupMessage("d0,grp1");
    grp1.debug().message("d1,msg1");

    grp2 = grp1.createGroup().setGroupMessage("d1,grp1");
    grp2.debug().message("d2,msg1")
        .debug().message("d2,msg2");

    grp1.debug().message("d1,msg2");

    final var iterator = protocol.iterator(is(LOWEST));

    assertInstanceOf(ProtocolStart.class, iterator.next());
    assertMessageEntry(iterator.next(), 0, true, false, "d0,msg1", DEBUG);
    assertGroupStartEntry(iterator.next(), 1, false, true, "d0,grp1", 3);
    assertMessageEntry(iterator.next(), 1, true, false, "d1,msg1", DEBUG);
    assertGroupStartEntry(iterator.next(), 2, false, false, "d1,grp1", 2);
    assertMessageEntry(iterator.next(), 2, true, false, "d2,msg1", DEBUG);
    assertMessageEntry(iterator.next(), 2, false, true, "d2,msg2", DEBUG);
    assertInstanceOf(GroupEndEntry.class, iterator.next());
    assertMessageEntry(iterator.next(), 1, false, true, "d1,msg2", DEBUG);
    assertInstanceOf(GroupEndEntry.class, iterator.next());
    assertInstanceOf(ProtocolEnd.class, iterator.next());
    assertFalse(iterator.hasNext());
  }


  @Test
  @DisplayName("A FLATTEN_ON_SINGLE_ENTRY group with a single message is flattened into its parent")
  void flattenOnSingleEntrySiblingGroup()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();

    protocol.createGroup().setGroupMessage("grp #1, header")
                          .debug().message("grp #1, msg #1")
            .getParent()
            .createGroup().setGroupMessage("grp #2, header").setVisibility(FLATTEN_ON_SINGLE_ENTRY)
                          .debug().message("grp #2, msg #1");

    final var iterator = protocol.iterator(is(LOWEST));

    assertInstanceOf(ProtocolStart.class, iterator.next());
    assertGroupStartEntry(iterator.next(), 1, true, false, "grp #1, header", 1);
    assertMessageEntry(iterator.next(), 1, true, true, "grp #1, msg #1", DEBUG);
    assertInstanceOf(GroupEndEntry.class, iterator.next());
    assertMessageEntry(iterator.next(), 0, false, true, "grp #2, msg #1", DEBUG);
    assertInstanceOf(ProtocolEnd.class, iterator.next());
    assertFalse(iterator.hasNext());
  }


  @Test
  @DisplayName("A protocol without matching messages yields only protocol start and end")
  void noMatchingMessages()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol().debug().message("msg");

    assertEntryTypes(protocol.iterator(isError()), ProtocolStart.class, ProtocolEnd.class);
  }


  static Stream<List<Level>> messageLevels()
  {
    return Stream.of(
        List.of(DEBUG),
        List.of(DEBUG, WARN, ERROR));
  }

  @ParameterizedTest(name = "levels {0}")
  @MethodSource("messageLevels")
  @DisplayName("Messages without groups are returned in order with depth 0; the first and last are marked as such")
  void messagesOnly(@NotNull List<Level> levels)
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();
    final var lastIdx = levels.size() - 1;

    for(var idx = 0; idx <= lastIdx; idx++)
      protocol.add(levels.get(idx)).message("msg #" + (idx + 1));

    final var iterator = protocol.iterator(is(LOWEST));

    assertInstanceOf(ProtocolStart.class, iterator.next());

    for(var idx = 0; idx <= lastIdx; idx++)
      assertMessageEntry(iterator.next(), 0, idx == 0, idx == lastIdx, "msg #" + (idx + 1), levels.get(idx));

    assertInstanceOf(ProtocolEnd.class, iterator.next());
    assertFalse(iterator.hasNext());
  }


  @Test
  @DisplayName("A group shown with header always contains its single message")
  void groupWithHeaderAndSingleMessage()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol().createGroup();

    protocol.setVisibility(SHOW_HEADER_ALWAYS)
        .setGroupMessage("Group")
        .error().message("Error");

    assertEntryTypes(protocol.iterator(is(LOWEST)), ProtocolStart.class, GroupStartEntry.class, MessageEntry.class,
        GroupEndEntry.class, ProtocolEnd.class);
  }


  @Test
  @DisplayName("Groups without header message are flattened into the parent group")
  void groupsWithoutHeaders()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol().createGroup()
        .setGroupMessage("Main header");

    final var grp1 = protocol.createGroup();
    final var grp2 = protocol.createGroup();
    final var grp3 = protocol.createGroup();

    grp1.info().message("msg 1 grp 1");
    grp1.info().message("msg 2 grp 1");
    grp2.info().message("msg grp 2");
    grp3.info().message("msg grp 3");

    assertEquals("""
        ■──Main header  {level=INFO}
           │
           ├──msg 1 grp 1  {level=INFO,tags=[default]}
           │
           ├──msg 2 grp 1  {level=INFO,tags=[default]}
           │
           ├──msg grp 2  {level=INFO,tags=[default]}
           │
           └──msg grp 3  {level=INFO,tags=[default]}
        """, protocol.toStringTree());

    final var entries = new ArrayList<String>();
    protocol.iterator(any()).forEachRemaining(entry -> entries.add(describe(entry)));

    assertEquals(List.of(
        "protocol-start",
        "group-start depth=1 first=true last=true messages=4 'Main header'",
        "message depth=1 first=true last=false 'msg 1 grp 1'",
        "message depth=1 first=false last=false 'msg 2 grp 1'",
        "message depth=1 first=false last=false 'msg grp 2'",
        "message depth=1 first=false last=true 'msg grp 3'",
        "group-end depth=1",
        "protocol-end"
    ), entries);
  }


  private static @NotNull String describe(@NotNull DepthEntry<String> entry)
  {
    return switch(entry) {
      case ProtocolStart<String> ignored -> "protocol-start";
      case ProtocolEnd<String> ignored -> "protocol-end";
      case GroupStartEntry<String> group -> "group-start depth=" + group.getDepth() + " first=" + group.isFirst() +
          " last=" + group.isLast() + " messages=" + group.getMessageCount() +
          " '" + group.getGroupMessage().getMessage() + "'";
      case GroupEndEntry<String> group -> "group-end depth=" + group.getDepth();
      case MessageEntry<String> message -> "message depth=" + message.getDepth() + " first=" + message.isFirst() +
          " last=" + message.isLast() + " '" + message.getMessage() + "'";
    };
  }
}
