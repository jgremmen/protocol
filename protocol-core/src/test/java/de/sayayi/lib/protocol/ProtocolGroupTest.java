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

import de.sayayi.lib.protocol.ProtocolIterator.GroupEndEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolEnd;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolStart;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashSet;

import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN_ON_SINGLE_ENTRY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.HIDDEN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ALWAYS;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_IF_NOT_EMPTY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ONLY;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isDebug;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isInfo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * @author Jeroen Gremmen
 */
@DisplayName("Protocol group")
class ProtocolGroupTest
{
  @Test
  @DisplayName("The group header is visible depending on visibility, header message and matching entries")
  void headerVisibility()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var gp = factory.createProtocol().createGroup();

    assertFalse(gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).isHeaderVisible(is(LOWEST)));
    assertFalse(gp.setVisibility(SHOW_HEADER_ALWAYS).isHeaderVisible(is(LOWEST)));
    assertFalse(gp.setVisibility(SHOW_HEADER_ONLY).isHeaderVisible(is(LOWEST)));
    assertFalse(gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).isHeaderVisible(is(LOWEST)));
    assertFalse(gp.setVisibility(FLATTEN).isHeaderVisible(is(LOWEST)));
    assertFalse(gp.setVisibility(HIDDEN).isHeaderVisible(is(LOWEST)));

    gp.setGroupMessage("Test");

    assertFalse(gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).isHeaderVisible(is(LOWEST)));
    assertTrue(gp.setVisibility(SHOW_HEADER_ALWAYS).isHeaderVisible(is(LOWEST)));
    assertTrue(gp.setVisibility(SHOW_HEADER_ONLY).isHeaderVisible(is(LOWEST)));
    assertFalse(gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).isHeaderVisible(is(LOWEST)));
    assertFalse(gp.setVisibility(FLATTEN).isHeaderVisible(is(LOWEST)));
    assertFalse(gp.setVisibility(HIDDEN).isHeaderVisible(is(LOWEST)));

    gp.debug().message("Msg #1");

    assertTrue(gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).isHeaderVisible(isDebug()));
    assertTrue(gp.setVisibility(SHOW_HEADER_ALWAYS).isHeaderVisible(isDebug()));
    assertTrue(gp.setVisibility(SHOW_HEADER_ONLY).isHeaderVisible(isDebug()));
    assertFalse(gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).isHeaderVisible(isDebug()));
    assertFalse(gp.setVisibility(FLATTEN).isHeaderVisible(isDebug()));
    assertFalse(gp.setVisibility(HIDDEN).isHeaderVisible(isDebug()));

    assertFalse(gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).isHeaderVisible(isInfo()));
    assertTrue(gp.setVisibility(SHOW_HEADER_ALWAYS).isHeaderVisible(isInfo()));
    assertTrue(gp.setVisibility(SHOW_HEADER_ONLY).isHeaderVisible(isInfo()));
    assertFalse(gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).isHeaderVisible(isInfo()));
    assertFalse(gp.setVisibility(FLATTEN).isHeaderVisible(isInfo()));
    assertFalse(gp.setVisibility(HIDDEN).isHeaderVisible(isInfo()));

    gp.info().message("Msg #2");

    assertTrue(gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).isHeaderVisible(isDebug()));
    assertTrue(gp.setVisibility(SHOW_HEADER_ALWAYS).isHeaderVisible(isDebug()));
    assertTrue(gp.setVisibility(SHOW_HEADER_ONLY).isHeaderVisible(isDebug()));
    assertTrue(gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).isHeaderVisible(isDebug()));
    assertFalse(gp.setVisibility(FLATTEN).isHeaderVisible(isDebug()));
    assertFalse(gp.setVisibility(HIDDEN).isHeaderVisible(isDebug()));

    gp.error().message("Msg #3");

    assertTrue(gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).isHeaderVisible(is(LOWEST)));
    assertTrue(gp.setVisibility(SHOW_HEADER_ALWAYS).isHeaderVisible(is(LOWEST)));
    assertTrue(gp.setVisibility(SHOW_HEADER_ONLY).isHeaderVisible(is(LOWEST)));
    assertTrue(gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).isHeaderVisible(is(LOWEST)));
    assertFalse(gp.setVisibility(FLATTEN).isHeaderVisible(is(LOWEST)));
    assertFalse(gp.setVisibility(HIDDEN).isHeaderVisible(is(LOWEST)));
  }


  @Test
  @DisplayName("The visible entry count depends on visibility, header message and number of entries")
  void visibleEntryCount()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var gp = factory.createProtocol().createGroup();

    assertEquals(0, gp.getVisibleEntryCount(is(LOWEST)));

    gp.setGroupMessage("Test").with("param1", "Huhu");

    assertEquals(1, gp.setVisibility(SHOW_HEADER_ONLY).getVisibleEntryCount(is(LOWEST)));
    assertEquals(1, gp.setVisibility(SHOW_HEADER_ALWAYS).getVisibleEntryCount(is(LOWEST)));
    assertEquals(0, gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).getVisibleEntryCount(is(LOWEST)));
    assertEquals(0, gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).getVisibleEntryCount(is(LOWEST)));
    assertEquals(0, gp.setVisibility(HIDDEN).getVisibleEntryCount(is(LOWEST)));
    assertEquals(0, gp.setVisibility(FLATTEN).getVisibleEntryCount(is(LOWEST)));

    gp.debug().message("msg #1");

    assertEquals(1, gp.setVisibility(SHOW_HEADER_ONLY).getVisibleEntryCount(is(LOWEST)));
    assertEquals(2, gp.setVisibility(SHOW_HEADER_ALWAYS).getVisibleEntryCount(is(LOWEST)));
    assertEquals(2, gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).getVisibleEntryCount(is(LOWEST)));
    assertEquals(1, gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).getVisibleEntryCount(is(LOWEST)));
    assertEquals(0, gp.setVisibility(HIDDEN).getVisibleEntryCount(is(LOWEST)));
    assertEquals(1, gp.setVisibility(FLATTEN).getVisibleEntryCount(is(LOWEST)));

    gp.debug().message("msg #2");

    assertEquals(1, gp.setVisibility(SHOW_HEADER_ONLY).getVisibleEntryCount(is(LOWEST)));
    assertEquals(3, gp.setVisibility(SHOW_HEADER_ALWAYS).getVisibleEntryCount(is(LOWEST)));
    assertEquals(3, gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).getVisibleEntryCount(is(LOWEST)));
    assertEquals(3, gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).getVisibleEntryCount(is(LOWEST)));
    assertEquals(0, gp.setVisibility(HIDDEN).getVisibleEntryCount(is(LOWEST)));
    assertEquals(2, gp.setVisibility(FLATTEN).getVisibleEntryCount(is(LOWEST)));
  }


  @Test
  @DisplayName("Without a header message, visibilities that show the header fall back to FLATTEN or HIDDEN")
  void effectiveVisibility()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var gp = factory.createProtocol().createGroup();

    // no group header
    assertEquals(HIDDEN, gp.setVisibility(SHOW_HEADER_ONLY).getEffectiveVisibility());
    assertEquals(FLATTEN, gp.setVisibility(SHOW_HEADER_ALWAYS).getEffectiveVisibility());
    assertEquals(FLATTEN, gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).getEffectiveVisibility());
    assertEquals(FLATTEN, gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).getEffectiveVisibility());
    assertEquals(HIDDEN, gp.setVisibility(HIDDEN).getEffectiveVisibility());
    assertEquals(FLATTEN, gp.setVisibility(FLATTEN).getEffectiveVisibility());

    gp.setGroupMessage("Test");

    // with group header
    assertEquals(SHOW_HEADER_ONLY, gp.setVisibility(SHOW_HEADER_ONLY).getEffectiveVisibility());
    assertEquals(SHOW_HEADER_ALWAYS, gp.setVisibility(SHOW_HEADER_ALWAYS).getEffectiveVisibility());
    assertEquals(SHOW_HEADER_IF_NOT_EMPTY, gp.setVisibility(SHOW_HEADER_IF_NOT_EMPTY).getEffectiveVisibility());
    assertEquals(FLATTEN_ON_SINGLE_ENTRY, gp.setVisibility(FLATTEN_ON_SINGLE_ENTRY).getEffectiveVisibility());
    assertEquals(HIDDEN, gp.setVisibility(HIDDEN).getEffectiveVisibility());
    assertEquals(FLATTEN, gp.setVisibility(FLATTEN).getEffectiveVisibility());
  }


  @Test
  @DisplayName("A nested group can be found by its name from the root protocol")
  void groupByName()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();
    protocol.createGroup().setName("group-1");
    final var gp2 = protocol.createGroup().setName("group-2");
    protocol.createGroup().setName("group-3");

    gp2.createGroup().setName("group-2-1");
    final var gp2_2 = gp2.createGroup().setName("group-2-2");

    //noinspection OptionalGetWithoutIsPresent
    assertEquals(gp2_2, protocol.getGroupByName("group-2-2").get());
  }


  @Test
  @DisplayName("forEachGroupByRegex() visits all groups whose name matches the regular expression")
  void groupsByRegex()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();
    protocol.createGroup().setName("group-1");
    final var gp2 = protocol.createGroup().setName("group-2");
    protocol.createGroup().setName("group-3");

    gp2.createGroup().setName("group-2-1");
    final var gp2_2 = gp2.createGroup().setName("group-2-2");

    final var protocolGroups = new LinkedHashSet<ProtocolGroup<String>>();
    protocol.forEachGroupByRegex("group.*-2", protocolGroups::add);

    assertEquals(2, protocolGroups.size());
    assertTrue(protocolGroups.contains(gp2));
    assertTrue(protocolGroups.contains(gp2_2));
  }


  @Test
  @DisplayName("A null visibility is rejected")
  void visibilityNull()
  {
    assertThrows(NullPointerException.class, () -> {
      //noinspection ConstantConditions
      StringProtocolFactory.createPlainTextFactory().createProtocol().createGroup().setVisibility(null);
    });
  }


  @Test
  @DisplayName("A null level limit is rejected")
  void levelLimitNull()
  {
    assertThrows(NullPointerException.class, () -> {
      //noinspection ConstantConditions
      StringProtocolFactory.createPlainTextFactory().createProtocol().createGroup().setLevelLimit(null);
    });
  }


  @Test
  @DisplayName("A group name must be unique in the whole protocol structure, including sibling subtrees")
  void duplicateGroupName()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();
    protocol.createGroup().setName("group-1");
    final var gp2 = protocol.createGroup().setName("group-2");
    protocol.createGroup().setName("group-3");

    final var gp21 = gp2.createGroup().setName("group-2-1");
    assertEquals("group-2-1", gp21.getName());

    final var gp22 = gp2.createGroup();
    final var exception = assertThrows(ProtocolException.class, () -> gp22.setName("group-3"));

    assertEquals("group name 'group-3' must be unique", exception.getMessage());
    assertNull(gp22.getName());
  }


  @Test
  @DisplayName("Formatting a protocol or its group reports the group depth and renders the same tree")
  void protocolGroupFormatter()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();
    final var groupProtocol = protocol.createGroup()
        .setVisibility(SHOW_HEADER_ALWAYS)
        .setGroupMessage("Group message");

    groupProtocol.warn().message("Warning");

    protocol.format(new ProtocolFormatter<String,Object>()
    {
      @Override
      public void init(@NotNull ProtocolFactory<String> factory, @NotNull MessageMatcher matcher, int estimatedGroupDepth) {
        assertEquals(1, estimatedGroupDepth);
      }

      @Override public void message(@NotNull MessageEntry<String> message) {}
      @Override public Object getResult() { return null; }
    }, any());

    groupProtocol.format(new ProtocolFormatter<String,Object>()
    {
      @Override
      public void init(@NotNull ProtocolFactory<String> factory, @NotNull MessageMatcher matcher, int estimatedGroupDepth) {
        assertEquals(1, estimatedGroupDepth);
      }

      @Override public void message(@NotNull MessageEntry<String> message) {}
      @Override public Object getResult() { return null; }
    }, any());

    final var expectedTree = """
        ■──Group message  {level=WARN}
           │
           └──Warning  {level=WARN,tags=[default]}
        """;

    assertEquals(expectedTree, protocol.toStringTree());
    assertEquals(expectedTree, groupProtocol.toStringTree());
  }


  @Test
  @DisplayName("A group with only a header shown always yields its header as a single message")
  void groupMessageOnly()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();

    final var protocolIterator = protocol.createGroup()
        .setVisibility(SHOW_HEADER_ALWAYS)
        .setGroupMessage("Group message")
        .iterator(isInfo());

    assertFalse(protocol.matches(isInfo()));
    assertInstanceOf(ProtocolStart.class, protocolIterator.next());
    assertInstanceOf(MessageEntry.class, protocolIterator.next());
    assertInstanceOf(ProtocolEnd.class, protocolIterator.next());

    assertFalse(protocolIterator.hasNext());
  }


  @Test
  @DisplayName("A FLATTEN_ON_SINGLE_ENTRY group is flattened with one message and shown with two")
  void flattenOnSingleMessage()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();

    final var group = protocol.createGroup()
        .setGroupMessage("Group")
        .setVisibility(FLATTEN_ON_SINGLE_ENTRY);

    group.info().message("msg1");

    assertTrue(protocol.matches(isInfo()));

    final var iterator1 = protocol.iterator(isInfo());
    assertInstanceOf(ProtocolStart.class, iterator1.next());
    assertInstanceOf(MessageEntry.class, iterator1.next());
    assertInstanceOf(ProtocolEnd.class, iterator1.next());

    group.error().message("msg2");

    assertTrue(protocol.matches(isInfo()));
    assertTrue(protocol.matches(isError()));

    final var iterator2 = protocol.iterator(isInfo());
    assertInstanceOf(ProtocolStart.class, iterator2.next());
    assertInstanceOf(GroupStartEntry.class, iterator2.next());
    assertInstanceOf(MessageEntry.class, iterator2.next());
    assertInstanceOf(MessageEntry.class, iterator2.next());
    assertInstanceOf(GroupEndEntry.class, iterator2.next());
    assertInstanceOf(ProtocolEnd.class, iterator2.next());
  }


  @Test
  @DisplayName("A FLATTEN_ON_SINGLE_ENTRY group with a message and a header-only subgroup is shown")
  void flattenOnSingleEntryWithSubgroup()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol = factory.createProtocol();

    final var group = protocol.createGroup()
        .setGroupMessage("Group")
        .setVisibility(FLATTEN_ON_SINGLE_ENTRY);

    group.info().message("msg1");

    assertTrue(protocol.matches(isInfo()));

    final var iterator1 = protocol.iterator(isInfo());
    assertInstanceOf(ProtocolStart.class, iterator1.next());
    assertInstanceOf(MessageEntry.class, iterator1.next());
    assertInstanceOf(ProtocolEnd.class, iterator1.next());

    group.createGroup()
        .setGroupMessage("Subgroup")
        .setVisibility(SHOW_HEADER_ALWAYS);

    assertTrue(protocol.matches(isInfo()));
    assertFalse(protocol.matches(isError()));

    final var iterator2 = protocol.iterator(isInfo());
    assertInstanceOf(ProtocolStart.class, iterator2.next());
    assertInstanceOf(GroupStartEntry.class, iterator2.next());
    assertInstanceOf(MessageEntry.class, iterator2.next());
    assertInstanceOf(MessageEntry.class, iterator2.next());
    assertInstanceOf(GroupEndEntry.class, iterator2.next());
    assertInstanceOf(ProtocolEnd.class, iterator2.next());
  }
}