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

import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.ProtocolIterator.GroupEndEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolEnd;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolStart;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN_ON_SINGLE_ENTRY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.HIDDEN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ALWAYS;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_IF_NOT_EMPTY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ONLY;
import static de.sayayi.lib.protocol.ProtocolIteratorAssertions.assertEntryTypes;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isDebug;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isInfo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests protocol groups: header visibility and visible entry counts for the different visibilities, the fallback
 * visibility without a header message, group names and their uniqueness, finding groups by name and by regular
 * expression, argument validation and the formatting of groups.
 *
 * @author Jeroen Gremmen
 * @since 0.1.0
 */
@DisplayName("Protocol group")
class ProtocolGroupTest
{
  /** Visibilities in the column order used by the expectation tables below. */
  private static final List<Visibility> VISIBILITIES = List.of(
      SHOW_HEADER_IF_NOT_EMPTY, SHOW_HEADER_ALWAYS, SHOW_HEADER_ONLY, FLATTEN_ON_SINGLE_ENTRY, FLATTEN, HIDDEN);

  private Protocol<String> protocol;


  @BeforeEach
  void createProtocol() {
    protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
  }


  /** Content of a group, applied to a newly created group. */
  enum GroupContent
  {
    EMPTY(group -> {}),
    HEADER(group -> group.setGroupMessage("header")),
    HEADER_AND_DEBUG(group -> {
      group.setGroupMessage("header");
      group.debug().message("debug");
    }),
    HEADER_AND_TWO_DEBUG(group -> {
      group.setGroupMessage("header");
      group.debug().message("debug 1");
      group.debug().message("debug 2");
    }),
    HEADER_DEBUG_AND_INFO(group -> {
      group.setGroupMessage("header");
      group.debug().message("debug");
      group.info().message("info");
    }),
    HEADER_DEBUG_INFO_AND_ERROR(group -> {
      group.setGroupMessage("header");
      group.debug().message("debug");
      group.info().message("info");
      group.error().message("error");
    });


    private final Consumer<ProtocolGroup<String>> setup;


    GroupContent(@NotNull Consumer<ProtocolGroup<String>> setup) {
      this.setup = setup;
    }
  }


  private @NotNull ProtocolGroup<String> createGroup(@NotNull GroupContent content, @NotNull Visibility visibility)
  {
    final var group = protocol.createGroup().setVisibility(visibility);
    content.setup.accept(group);

    return group;
  }


  /**
   * Creates one test case per visibility from a row of the expectation table.
   *
   * @param expected  expected values in the order of {@link #VISIBILITIES}
   */
  private static @NotNull Stream<Arguments> row(@NotNull GroupContent content, @NotNull String matcherName,
                                                @NotNull MessageMatcher matcher, Object... expected)
  {
    final var cases = new ArrayList<Arguments>();

    for(var n = 0; n < VISIBILITIES.size(); n++)
      cases.add(arguments(content, VISIBILITIES.get(n), matcherName, matcher, expected[n]));

    return cases.stream();
  }


  static Stream<Arguments> headerVisibilityCases()
  {
    return Stream.of(
        //                                                          IF_NOT_EMPTY ALWAYS ONLY  FOSE   FLATTEN HIDDEN
        row(GroupContent.EMPTY, "is(lowest)", is(LOWEST),                   false, false, false, false, false, false),
        row(GroupContent.HEADER, "is(lowest)", is(LOWEST),                  false, true,  true,  false, false, false),
        row(GroupContent.HEADER_AND_DEBUG, "isDebug()", isDebug(),          true,  true,  true,  false, false, false),
        row(GroupContent.HEADER_AND_DEBUG, "isInfo()", isInfo(),            false, true,  true,  false, false, false),
        row(GroupContent.HEADER_DEBUG_AND_INFO, "isDebug()", isDebug(),     true,  true,  true,  true,  false, false),
        row(GroupContent.HEADER_DEBUG_INFO_AND_ERROR, "is(lowest)", is(LOWEST),
                                                                            true,  true,  true,  true,  false, false)
    ).flatMap(s -> s);
  }

  @ParameterizedTest(name = "{0}, {1}, {2} -> {4}")
  @MethodSource("headerVisibilityCases")
  @DisplayName("The group header is visible depending on visibility, header message and matching entries")
  void headerVisibility(GroupContent content, Visibility visibility, String matcherName, MessageMatcher matcher,
                        boolean expected) {
    assertEquals(expected, createGroup(content, visibility).isHeaderVisible(matcher));
  }


  static Stream<Arguments> visibleEntryCountCases()
  {
    return Stream.of(
        //                                                          IF_NOT_EMPTY ALWAYS ONLY  FOSE   FLATTEN HIDDEN
        row(GroupContent.EMPTY, "is(lowest)", is(LOWEST),                   0,     0,     0,     0,     0,     0),
        row(GroupContent.HEADER, "is(lowest)", is(LOWEST),                  0,     1,     1,     0,     0,     0),
        row(GroupContent.HEADER_AND_DEBUG, "is(lowest)", is(LOWEST),        2,     2,     1,     1,     1,     0),
        row(GroupContent.HEADER_AND_TWO_DEBUG, "is(lowest)", is(LOWEST),    3,     3,     1,     3,     2,     0)
    ).flatMap(s -> s);
  }

  @ParameterizedTest(name = "{0}, {1} -> {4}")
  @MethodSource("visibleEntryCountCases")
  @DisplayName("The visible entry count depends on visibility, header message and number of entries")
  void visibleEntryCount(GroupContent content, Visibility visibility, String matcherName, MessageMatcher matcher,
                         int expected) {
    assertEquals(expected, createGroup(content, visibility).getVisibleEntryCount(matcher));
  }


  static Stream<Arguments> effectiveVisibilityCases()
  {
    return Stream.of(
        //                                                          IF_NOT_EMPTY ALWAYS ONLY  FOSE   FLATTEN HIDDEN
        row(GroupContent.EMPTY, "-", any(),
            FLATTEN, FLATTEN, HIDDEN, FLATTEN, FLATTEN, HIDDEN),
        row(GroupContent.HEADER, "-", any(),
            SHOW_HEADER_IF_NOT_EMPTY, SHOW_HEADER_ALWAYS, SHOW_HEADER_ONLY, FLATTEN_ON_SINGLE_ENTRY, FLATTEN, HIDDEN)
    ).flatMap(s -> s);
  }

  @ParameterizedTest(name = "{0}, {1} -> {4}")
  @MethodSource("effectiveVisibilityCases")
  @DisplayName("Without a header message, visibilities that show the header fall back to FLATTEN or HIDDEN")
  void effectiveVisibility(GroupContent content, Visibility visibility, String matcherName, MessageMatcher matcher,
                           Visibility expected) {
    assertEquals(expected, createGroup(content, visibility).getEffectiveVisibility());
  }




  /** Groups of the tree created by {@link #createNamedGroupTree()}. */
  private record NamedGroupTree(ProtocolGroup<String> group2, ProtocolGroup<String> group22) {}


  /**
   * Creates the named groups {@code group-1}, {@code group-2} (with subgroups {@code group-2-1} and
   * {@code group-2-2}) and {@code group-3}.
   */
  private @NotNull NamedGroupTree createNamedGroupTree()
  {
    protocol.createGroup().setName("group-1");
    final var group2 = protocol.createGroup().setName("group-2");
    protocol.createGroup().setName("group-3");

    group2.createGroup().setName("group-2-1");
    final var group22 = group2.createGroup().setName("group-2-2");

    return new NamedGroupTree(group2, group22);
  }


  @Test
  @DisplayName("A nested group can be found by its name from the root protocol")
  void groupByName()
  {
    final var tree = createNamedGroupTree();

    assertEquals(tree.group22(), protocol.getGroupByName("group-2-2").orElseThrow());
  }


  @Test
  @DisplayName("forEachGroupByRegex() visits all groups whose name matches the regular expression")
  void groupsByRegex()
  {
    final var tree = createNamedGroupTree();
    final var protocolGroups = new LinkedHashSet<ProtocolGroup<String>>();

    protocol.forEachGroupByRegex("group.*-2", protocolGroups::add);

    assertEquals(Set.of(tree.group2(), tree.group22()), protocolGroups);
  }


  @Test
  @DisplayName("A group name must be unique in the whole protocol structure, including sibling subtrees")
  void duplicateGroupName()
  {
    final var tree = createNamedGroupTree();
    final var group = tree.group2().createGroup();
    final var exception = assertThrows(ProtocolException.class, () -> group.setName("group-3"));

    assertEquals("group name 'group-3' must be unique", exception.getMessage());
    assertNull(group.getName());
  }


  @SuppressWarnings("DataFlowIssue")
  static Stream<Arguments> nullArguments()
  {
    return Stream.of(
        arguments("setVisibility(null)", (Consumer<ProtocolGroup<String>>)group -> group.setVisibility(null)),
        arguments("setLevelLimit(null)", (Consumer<ProtocolGroup<String>>)group -> group.setLevelLimit(null))
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("nullArguments")
  @DisplayName("A null visibility or level limit is rejected")
  void nullArgument(String description, Consumer<ProtocolGroup<String>> setter)
  {
    final var group = protocol.createGroup();

    assertThrows(NullPointerException.class, () -> setter.accept(group));
  }


  @Test
  @DisplayName("Formatting a protocol or its group reports the group depth and renders the same tree")
  void protocolGroupFormatter()
  {
    final var groupProtocol = protocol.createGroup()
        .setVisibility(SHOW_HEADER_ALWAYS)
        .setGroupMessage("Group message");

    groupProtocol.warn().message("Warning");

    protocol.format(new ProtocolFormatter<>()
    {
      @Override
      public void init(@NotNull ProtocolFactory<String> factory, @NotNull MessageMatcher matcher, int estimatedGroupDepth) {
        assertEquals(1, estimatedGroupDepth);
      }

      @Override public void message(@NotNull MessageEntry<String> message) {}
      @Override public Object getResult() { return null; }
    }, any());

    groupProtocol.format(new ProtocolFormatter<>()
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
    final var protocolIterator = protocol.createGroup()
        .setVisibility(SHOW_HEADER_ALWAYS)
        .setGroupMessage("Group message")
        .iterator(isInfo());

    assertFalse(protocol.matches(isInfo()));
    assertEntryTypes(protocolIterator, ProtocolStart.class, MessageEntry.class, ProtocolEnd.class);
  }




  /**
   * Creates a {@code FLATTEN_ON_SINGLE_ENTRY} group with header and a single info message. The group is flattened, so
   * iterating the protocol returns the message only.
   */
  private @NotNull ProtocolGroup<String> createFlattenOnSingleEntryGroup()
  {
    final var group = protocol.createGroup()
        .setGroupMessage("Group")
        .setVisibility(FLATTEN_ON_SINGLE_ENTRY);

    group.info().message("msg1");

    assertTrue(protocol.matches(isInfo()));
    assertEntryTypes(protocol.iterator(isInfo()), ProtocolStart.class, MessageEntry.class, ProtocolEnd.class);

    return group;
  }


  @Test
  @DisplayName("A FLATTEN_ON_SINGLE_ENTRY group is flattened with one message and shown with two")
  void flattenOnSingleMessage()
  {
    createFlattenOnSingleEntryGroup().error().message("msg2");

    assertTrue(protocol.matches(isInfo()));
    assertTrue(protocol.matches(isError()));
    assertEntryTypes(protocol.iterator(isInfo()), ProtocolStart.class, GroupStartEntry.class, MessageEntry.class,
        MessageEntry.class, GroupEndEntry.class, ProtocolEnd.class);
  }


  @Test
  @DisplayName("A FLATTEN_ON_SINGLE_ENTRY group with a message and a header-only subgroup is shown")
  void flattenOnSingleEntryWithSubgroup()
  {
    createFlattenOnSingleEntryGroup().createGroup()
        .setGroupMessage("Subgroup")
        .setVisibility(SHOW_HEADER_ALWAYS);

    assertTrue(protocol.matches(isInfo()));
    assertFalse(protocol.matches(isError()));
    assertEntryTypes(protocol.iterator(isInfo()), ProtocolStart.class, GroupStartEntry.class, MessageEntry.class,
        MessageEntry.class, GroupEndEntry.class, ProtocolEnd.class);
  }
}
