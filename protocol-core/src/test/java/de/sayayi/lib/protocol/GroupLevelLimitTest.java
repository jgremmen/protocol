/*
 * Copyright 2020 Jeroen Gremmen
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
import de.sayayi.lib.protocol.ProtocolIterator.GroupMessageEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolEnd;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolStart;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN_ON_SINGLE_ENTRY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ONLY;
import static de.sayayi.lib.protocol.ProtocolIteratorAssertions.assertEntryTypes;
import static de.sayayi.lib.protocol.ProtocolIteratorAssertions.assertGroupStartEntry;
import static de.sayayi.lib.protocol.ProtocolIteratorAssertions.assertMessageEntry;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.between;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isInfo;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the level limit of protocol groups: messages more severe than the level limit of their group are reported with
 * the limit level, and the lowest level limit of all enclosing groups applies.
 *
 * @author Jeroen Gremmen
 * @since 0.4.1
 */
@DisplayName("Group level limit")
class GroupLevelLimitTest
{
  @Test
  @DisplayName("Messages more severe than the group level limit are reported with the limit level")
  void levelLimitCapsMessageLevels()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var gp = factory.createProtocol().createGroup();

    gp.setGroupMessage("Test");
    gp.debug().message("Msg #1");
    gp.info().message("Msg #2");
    gp.error().message("Msg #3");

    gp.setLevelLimit(WARN);

    assertFalse(gp.matches(isError()));

    final var iterator = gp.iterator(isInfo());

    assertInstanceOf(ProtocolIterator.ProtocolStart.class, iterator.next());
    assertInstanceOf(ProtocolIterator.GroupStartEntry.class, iterator.next());
    assertMessageEntry(iterator.next(), 1, true, false, "Msg #2", INFO);
    assertMessageEntry(iterator.next(), 1, false, true, "Msg #3", WARN);
    assertInstanceOf(ProtocolIterator.GroupEndEntry.class, iterator.next());
    assertInstanceOf(ProtocolIterator.ProtocolEnd.class, iterator.next());
  }


  @Test
  @DisplayName("The lowest level limit of all enclosing groups applies to a message")
  void levelLimitOfParentGroupApplies()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var p = factory.createProtocol();
    final var gp1 = p.createGroup().createGroup();
    final var gp2 = gp1.createGroup().createGroup();

    gp2.setVisibility(FLATTEN_ON_SINGLE_ENTRY).error().message("msg").setLevelLimit(ERROR);
    gp1.setLevelLimit(WARN);

    final var iterator = p.iterator(is(LOWEST));

    assertInstanceOf(ProtocolIterator.ProtocolStart.class, iterator.next());
    assertMessageEntry(iterator.next(), 0, true, true, "msg", WARN);
    assertInstanceOf(ProtocolIterator.ProtocolEnd.class, iterator.next());
  }


  @Test
  @DisplayName("Messages in nested groups without level limit keep their level")
  void nestedGroupWithoutLevelLimitKeepsLevels()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final var outer = protocol.createGroup();
    outer.setGroupMessage("A");
    outer.info().message("a-info");

    final var inner = outer.createGroup().setVisibility(FLATTEN);
    inner.debug().message("b-debug");
    inner.error().message("b-error");

    final var anyIterator = protocol.iterator(any());

    assertInstanceOf(ProtocolStart.class, anyIterator.next());
    assertGroupStartEntry(anyIterator.next(), 1, true, true, "A", 3);
    assertMessageEntry(anyIterator.next(), 1, true, false, "a-info", INFO);
    assertMessageEntry(anyIterator.next(), 1, false, false, "b-debug", DEBUG);
    assertMessageEntry(anyIterator.next(), 1, false, true, "b-error", ERROR);

    // the ERROR message is not capped to the header level INFO of the enclosing group, so it is not matched
    final var debugToInfoIterator = protocol.iterator(between(DEBUG, INFO));

    assertInstanceOf(ProtocolStart.class, debugToInfoIterator.next());
    assertGroupStartEntry(debugToInfoIterator.next(), 1, true, true, "A", 2);
    assertMessageEntry(debugToInfoIterator.next(), 1, true, false, "a-info", INFO);
    assertMessageEntry(debugToInfoIterator.next(), 1, false, true, "b-debug", DEBUG);
    assertEntryTypes(debugToInfoIterator, GroupEndEntry.class, ProtocolEnd.class);
  }


  static Stream<Arguments> nestedLevelLimits()
  {
    return Stream.of(
        arguments(HIGHEST, HIGHEST, ERROR, ERROR),
        arguments(WARN, HIGHEST, WARN, ERROR),
        arguments(HIGHEST, WARN, WARN, WARN),
        arguments(WARN, INFO, INFO, INFO),
        arguments(INFO, WARN, INFO, WARN),
        arguments(INFO, ERROR, INFO, ERROR));
  }

  @ParameterizedTest(name = "outer limit {0}, inner limit {1} -> {2}, inner group on its own -> {3}")
  @MethodSource("nestedLevelLimits")
  @DisplayName("An ERROR message in a nested group is capped by the lowest level limit of the iterated groups")
  void nestedLevelLimitsCombine(Level outerLimit, Level innerLimit, Level expectedLevel, Level expectedInnerLevel)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final var outer = protocol.createGroup().setLevelLimit(outerLimit);
    outer.setGroupMessage("A");

    final var inner = outer.createGroup().setLevelLimit(innerLimit);
    inner.setGroupMessage("B");
    inner.error().message("msg");

    final var iterator = protocol.iterator(any());

    assertInstanceOf(ProtocolStart.class, iterator.next());
    assertGroupStartEntry(iterator.next(), 1, true, true, "A", 1);
    assertGroupStartEntry(iterator.next(), 2, true, true, "B", 1);
    assertMessageEntry(iterator.next(), 2, true, true, "msg", expectedLevel);
    assertEntryTypes(iterator, GroupEndEntry.class, GroupEndEntry.class, ProtocolEnd.class);

    assertAll(
        () -> assertEquals(List.of(expectedLevel, expectedLevel), headerLevels(protocol.iterator(any())),
            "header levels iterating protocol"),
        () -> assertEquals(List.of(expectedLevel, expectedLevel), headerLevels(outer.iterator(any())),
            "header levels iterating outer group"),
        () -> assertEquals(List.of(expectedLevel), messageLevels(outer.iterator(any())),
            "message level iterating outer group"),
        () -> assertEquals(List.of(expectedInnerLevel), headerLevels(inner.iterator(any())),
            "header level iterating inner group"),
        () -> assertEquals(List.of(expectedInnerLevel), messageLevels(inner.iterator(any())),
            "message level iterating inner group"),
        () -> assertEquals(Level.equals(expectedLevel, ERROR), protocol.matches(isError()),
            "protocol matches ERROR"),
        () -> assertEquals(Level.equals(expectedLevel, ERROR), outer.matches(isError()),
            "outer group matches ERROR"),
        () -> assertEquals(Level.equals(expectedInnerLevel, ERROR), inner.matches(isError()),
            "inner group matches ERROR"),
        () -> assertSame(innerLimit, inner.getLevelLimit(), "inner group returns its own level limit"));
  }


  @Test
  @DisplayName("A subgroup queried on its own is not affected by the level limits of its enclosing groups")
  void subgroupQueriesIgnoreEnclosingLevelLimits()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final var outer = protocol.createGroup().setLevelLimit(INFO);
    outer.setGroupMessage("A");
    outer.warn().message("a1");

    final var inner = outer.createGroup();
    inner.setGroupMessage("B");
    inner.error().message("b1");

    final var debugToInfo = between(DEBUG, INFO);

    assertAll(
        // queried from the protocol or the outer group, the level limit INFO of the outer group caps b1
        () -> assertEquals(4, protocol.getVisibleEntryCount(debugToInfo), "protocol visible entry count"),
        () -> assertEquals(4, outer.getVisibleEntryCount(debugToInfo), "outer group visible entry count"),
        () -> assertEquals(List.of(INFO, INFO), messageLevels(outer.iterator(any())),
            "message levels iterating outer group"),
        () -> assertFalse(outer.matches(isError()), "outer group matches ERROR"),

        // queried on its own, the inner group has no level limit, so b1 remains at level ERROR
        () -> assertEquals(0, inner.getVisibleEntryCount(debugToInfo), "inner group visible entry count"),
        () -> assertFalse(inner.isHeaderVisible(debugToInfo), "inner group header visible"),
        () -> assertFalse(inner.matches(debugToInfo), "inner group matches"),
        () -> assertTrue(inner.matches(isError()), "inner group matches ERROR"),
        () -> assertEquals(List.of(ERROR), headerLevels(inner.iterator(any())),
            "header level iterating inner group"),
        () -> assertEquals(List.of(ERROR), messageLevels(inner.iterator(any())),
            "message level iterating inner group"),
        () -> assertEquals("""
            ■──B  {level=ERROR}
               │
               └──b1  {level=ERROR,tags=[default]}
            """, inner.toStringTree(), "inner group formatted"));
  }


  @Test
  @DisplayName("The header of a header-only group is reported with the level capped by the level limit")
  void headerOnlyGroupLevelIsCapped()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final var outer = protocol.createGroup().setLevelLimit(WARN);

    final var inner = outer.createGroup().setVisibility(SHOW_HEADER_ONLY);
    inner.setGroupMessage("header");
    inner.error().message("msg");

    final var iterator = protocol.iterator(any());

    assertInstanceOf(ProtocolStart.class, iterator.next());

    final var groupMessage = assertInstanceOf(GroupMessageEntry.class, iterator.next());

    assertAll(
        () -> assertEquals("header", groupMessage.getMessage()),
        () -> assertEquals(WARN, groupMessage.getLevel()));
    assertEntryTypes(iterator, ProtocolEnd.class);
  }


  /**
   * Returns the levels of the message entries produced by {@code iterator}, in iteration order.
   */
  private static @NotNull List<Level> messageLevels(@NotNull ProtocolIterator<String> iterator)
  {
    final var levels = new ArrayList<Level>();

    iterator.forEachRemaining(entry -> {
      if (entry instanceof MessageEntry<String> message)
        levels.add(message.getLevel());
    });

    return levels;
  }


  /**
   * Returns the header levels of the group start entries produced by {@code iterator}, in iteration order.
   */
  private static @NotNull List<Level> headerLevels(@NotNull ProtocolIterator<String> iterator)
  {
    final var levels = new ArrayList<Level>();

    iterator.forEachRemaining(entry -> {
      if (entry instanceof GroupStartEntry<String> groupStart)
        levels.add(groupStart.getGroupMessage().getLevel());
    });

    return levels;
  }
}
