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

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN_ON_SINGLE_ENTRY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ALWAYS;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * @author Jeroen Gremmen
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
    GroupStartEntry<String> grpEntry;
    MessageEntry<String> msgEntry;

    assertInstanceOf(ProtocolIterator.ProtocolStart.class, iterator.next());

    msgEntry = (MessageEntry<String>)iterator.next();
    assertTrue(msgEntry.isFirst());
    assertFalse(msgEntry.isLast());
    assertEquals(0, msgEntry.getDepth());
    assertEquals("d0,msg1", msgEntry.getMessage());

    grpEntry = (GroupStartEntry<String>)iterator.next();
    assertFalse(grpEntry.isFirst());
    assertTrue(grpEntry.isLast());
    assertEquals(1, grpEntry.getDepth());
    assertEquals("d0,grp1", grpEntry.getGroupMessage().getMessage());
    assertEquals(3, grpEntry.getMessageCount());

    msgEntry = (MessageEntry<String>)iterator.next();
    assertTrue(msgEntry.isFirst());
    assertFalse(msgEntry.isLast());
    assertEquals(1, msgEntry.getDepth());
    assertEquals("d1,msg1", msgEntry.getMessage());

    grpEntry = (GroupStartEntry<String>)iterator.next();
    assertFalse(grpEntry.isFirst());
    assertFalse(grpEntry.isLast());
    assertEquals(2, grpEntry.getDepth());
    assertEquals("d1,grp1", grpEntry.getGroupMessage().getMessage());
    assertEquals(2, grpEntry.getMessageCount());

    msgEntry = (MessageEntry<String>)iterator.next();
    assertTrue(msgEntry.isFirst());
    assertFalse(msgEntry.isLast());
    assertEquals(2, msgEntry.getDepth());
    assertEquals("d2,msg1", msgEntry.getMessage());

    msgEntry = (MessageEntry<String>)iterator.next();
    assertFalse(msgEntry.isFirst());
    assertTrue(msgEntry.isLast());
    assertEquals(2, msgEntry.getDepth());
    assertEquals("d2,msg2", msgEntry.getMessage());

    assertInstanceOf(ProtocolIterator.GroupEndEntry.class, iterator.next());

    msgEntry = (MessageEntry<String>)iterator.next();
    assertFalse(msgEntry.isFirst());
    assertTrue(msgEntry.isLast());
    assertEquals(1, msgEntry.getDepth());
    assertEquals("d1,msg2", msgEntry.getMessage());

    assertInstanceOf(ProtocolIterator.GroupEndEntry.class, iterator.next());
    assertInstanceOf(ProtocolIterator.ProtocolEnd.class, iterator.next());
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
    GroupStartEntry<String> grpEntry;
    MessageEntry<String> msgEntry;

    assertInstanceOf(ProtocolIterator.ProtocolStart.class, iterator.next());

    grpEntry = (GroupStartEntry<String>)iterator.next();
    assertTrue(grpEntry.isFirst());
    assertFalse(grpEntry.isLast());
    assertEquals(1, grpEntry.getDepth());
    assertEquals("grp #1, header", grpEntry.getGroupMessage().getMessage());

    msgEntry = (MessageEntry<String>)iterator.next();
    assertTrue(msgEntry.isFirst());
    assertTrue(msgEntry.isLast());
    assertEquals(1, msgEntry.getDepth());
    assertEquals("grp #1, msg #1", msgEntry.getMessage());

    assertInstanceOf(ProtocolIterator.GroupEndEntry.class, iterator.next());

    msgEntry = (MessageEntry<String>)iterator.next();
    assertFalse(msgEntry.isFirst());
    assertTrue(msgEntry.isLast());
    assertEquals(0, msgEntry.getDepth());
    assertEquals("grp #2, msg #1", msgEntry.getMessage());

    assertInstanceOf(ProtocolIterator.ProtocolEnd.class, iterator.next());
  }


  @Test
  @DisplayName("A protocol without matching messages yields only protocol start and end")
  void noMatchingMessages()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol().debug().message("msg");
    final var iterator = protocol.iterator(isError());

    assertInstanceOf(ProtocolIterator.ProtocolStart.class, iterator.next());
    assertInstanceOf(ProtocolIterator.ProtocolEnd.class, iterator.next());
  }


  @Test
  @DisplayName("A single message is both the first and the last entry")
  void singleMessage()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol().debug().message("msg #1");
    final var iterator = protocol.iterator(is(LOWEST));

    DepthEntry<String> entry;
    MessageEntry<String> message;

    assertInstanceOf(ProtocolIterator.ProtocolStart.class, iterator.next());

    // msg 1
    assertTrue(iterator.hasNext());
    entry = iterator.next();
    assertInstanceOf(MessageEntry.class, entry);
    message = (MessageEntry<String>)entry;
    assertEquals(0, message.getDepth());
    assertTrue(message.isFirst());
    assertTrue(message.isLast());
    assertEquals("msg #1", message.getMessage());
    assertEquals(DEBUG, message.getLevel());

    assertInstanceOf(ProtocolIterator.ProtocolEnd.class, iterator.next());
  }


  @Test
  @DisplayName("Messages without groups are returned in order with depth 0")
  void messagesOnly()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();

    protocol.debug().message("msg #1")
            .warn().message("msg #2")
            .error().message("msg #3");

    final var iterator = protocol.iterator(is(LOWEST));

    DepthEntry<String> entry;
    MessageEntry<String> message;

    assertInstanceOf(ProtocolIterator.ProtocolStart.class, iterator.next());

    // msg 1
    assertTrue(iterator.hasNext());
    entry = iterator.next();
    assertInstanceOf(MessageEntry.class, entry);
    message = (MessageEntry<String>)entry;
    assertEquals(0, message.getDepth());
    assertTrue(message.isFirst());
    assertFalse(message.isLast());
    assertEquals("msg #1", message.getMessage());
    assertEquals(DEBUG, message.getLevel());

    // msg 2
    assertTrue(iterator.hasNext());
    entry = iterator.next();
    assertInstanceOf(MessageEntry.class, entry);
    message = (MessageEntry<String>)entry;
    assertEquals(0, message.getDepth());
    assertFalse(message.isFirst());
    assertFalse(message.isLast());
    assertEquals("msg #2", message.getMessage());
    assertEquals(WARN, message.getLevel());

    // msg 3
    assertTrue(iterator.hasNext());
    entry = iterator.next();
    assertInstanceOf(MessageEntry.class, entry);
    message = (MessageEntry<String>)entry;
    assertEquals(0, message.getDepth());
    assertFalse(message.isFirst());
    assertTrue(message.isLast());
    assertEquals("msg #3", message.getMessage());
    assertEquals(ERROR, message.getLevel());

    assertInstanceOf(ProtocolIterator.ProtocolEnd.class, iterator.next());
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

    final var iterator = protocol.iterator(is(LOWEST));

    assertInstanceOf(ProtocolIterator.ProtocolStart.class, iterator.next());
    assertInstanceOf(GroupStartEntry.class, iterator.next());
    assertInstanceOf(MessageEntry.class, iterator.next());
    assertInstanceOf(ProtocolIterator.GroupEndEntry.class, iterator.next());
    assertInstanceOf(ProtocolIterator.ProtocolEnd.class, iterator.next());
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
