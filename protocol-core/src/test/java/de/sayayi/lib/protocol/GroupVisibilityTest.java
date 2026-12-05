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

import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.ProtocolIterator.GroupEndEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN_ON_SINGLE_ENTRY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.HIDDEN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ALWAYS;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_IF_NOT_EMPTY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ONLY;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.between;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the rendering of protocol groups for all {@link Visibility} values and combinations of nested groups.
 * <p>
 * Each test case consists of a protocol structure and the expected rendering:
 * <ul>
 *   <li>
 *     The structure is built with {@link #protocol(Node...)}, {@link #group(Visibility, String, Node...)} (group with
 *     header message), {@link #headerless(Visibility, Node...)} (group without header message),
 *     {@link #limited(Level, Group)} (group with level limit) and {@link #debug(String)}, {@link #info(String)},
 *     {@link #warn(String)}, {@link #error(String)} (messages).
 *   </li>
 *   <li>
 *     The rendering contains one line per visible entry. Group headers are shown as {@code [header]}, the entries of a
 *     group are indented by 2 spaces. A group header without visible entries (header only) is shown as {@code [header]}
 *     without indented lines below.
 *   </li>
 * </ul>
 * In addition to the rendering, every test case verifies that the query API agrees with it:
 * {@link ProtocolQueryable#getVisibleEntryCount(MessageMatcher)} for the protocol and for every group,
 * {@link ProtocolGroup#isHeaderVisible(MessageMatcher)} for every group header that is neither suppressed nor affected
 * by the level limit of an ancestor, and {@link GroupStartEntry#getMessageCount()} for every rendered group.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Group visibility")
class GroupVisibilityTest
{
  /**
   * Tests the rendering of a single group with header message for each visibility.
   */
  @Nested
  @DisplayName("Single group with header message")
  class SingleGroupWithHeader
  {
    static Stream<Arguments> singleGroupWithHeaderCases()
    {
      return Stream.of(
          // SHOW_HEADER_ALWAYS
          arguments("SHOW_HEADER_ALWAYS without messages shows the header only",
              protocol(
                  group(SHOW_HEADER_ALWAYS, "G")),
              """
              [G]
              """),
          arguments("SHOW_HEADER_ALWAYS with 1 message shows header and message",
              protocol(
                  group(SHOW_HEADER_ALWAYS, "G",
                      info("m1"))),
              """
              [G]
                m1
              """),
          arguments("SHOW_HEADER_ALWAYS with 2 messages shows header and messages",
              protocol(
                  group(SHOW_HEADER_ALWAYS, "G",
                      info("m1"),
                      info("m2"))),
              """
              [G]
                m1
                m2
              """),

          // SHOW_HEADER_IF_NOT_EMPTY
          arguments("SHOW_HEADER_IF_NOT_EMPTY without messages shows nothing",
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "G")),
              ""),
          arguments("SHOW_HEADER_IF_NOT_EMPTY with 1 message shows header and message",
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "G",
                      info("m1"))),
              """
              [G]
                m1
              """),
          arguments("SHOW_HEADER_IF_NOT_EMPTY with 2 messages shows header and messages",
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "G",
                      info("m1"),
                      info("m2"))),
              """
              [G]
                m1
                m2
              """),

          // SHOW_HEADER_ONLY
          arguments("SHOW_HEADER_ONLY without messages shows the header only",
              protocol(
                  group(SHOW_HEADER_ONLY, "G")),
              """
              [G]
              """),
          arguments("SHOW_HEADER_ONLY with 1 message shows the header only",
              protocol(
                  group(SHOW_HEADER_ONLY, "G",
                      info("m1"))),
              """
              [G]
              """),
          arguments("SHOW_HEADER_ONLY with 2 messages shows the header only",
              protocol(
                  group(SHOW_HEADER_ONLY, "G",
                      info("m1"),
                      info("m2"))),
              """
              [G]
              """),

          // FLATTEN
          arguments("FLATTEN without messages shows nothing",
              protocol(
                  group(FLATTEN, "G")),
              ""),
          arguments("FLATTEN with 1 message shows the message without header",
              protocol(
                  group(FLATTEN, "G",
                      info("m1"))),
              """
              m1
              """),
          arguments("FLATTEN with 2 messages shows the messages without header",
              protocol(
                  group(FLATTEN, "G",
                      info("m1"),
                      info("m2"))),
              """
              m1
              m2
              """),

          // FLATTEN_ON_SINGLE_ENTRY
          arguments("FLATTEN_ON_SINGLE_ENTRY without messages shows nothing",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "G")),
              ""),
          arguments("FLATTEN_ON_SINGLE_ENTRY with 1 message shows the message without header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "G",
                      info("m1"))),
              """
              m1
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY with 2 messages shows header and messages",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "G",
                      info("m1"),
                      info("m2"))),
              """
              [G]
                m1
                m2
              """),

          // HIDDEN
          arguments("HIDDEN without messages shows nothing",
              protocol(
                  group(HIDDEN, "G")),
              ""),
          arguments("HIDDEN with 1 message shows nothing",
              protocol(
                  group(HIDDEN, "G",
                      info("m1"))),
              ""),
          arguments("HIDDEN with 2 messages shows nothing",
              protocol(
                  group(HIDDEN, "G",
                      info("m1"),
                      info("m2"))),
              "")
      );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("singleGroupWithHeaderCases")
    @DisplayName("A group with header message is rendered according to its visibility")
    void singleGroupWithHeader(String description, List<Node> protocol, String expected) {
      assertRendering(any(), protocol, expected);
    }
  }




  /**
   * Tests the rendering of a single group without header message, based on its effective visibility.
   */
  @Nested
  @DisplayName("Single group without header message")
  class SingleGroupWithoutHeader
  {
    static Stream<Arguments> singleGroupWithoutHeaderCases()
    {
      return Stream.of(
          // SHOW_HEADER_ALWAYS, SHOW_HEADER_IF_NOT_EMPTY and FLATTEN_ON_SINGLE_ENTRY become FLATTEN
          arguments("SHOW_HEADER_ALWAYS without header and without messages shows nothing",
              protocol(
                  headerless(SHOW_HEADER_ALWAYS)),
              ""),
          arguments("SHOW_HEADER_ALWAYS without header and with 1 message is flattened",
              protocol(
                  headerless(SHOW_HEADER_ALWAYS,
                      info("m1"))),
              """
              m1
              """),
          arguments("SHOW_HEADER_ALWAYS without header and with 2 messages is flattened",
              protocol(
                  headerless(SHOW_HEADER_ALWAYS,
                      info("m1"),
                      info("m2"))),
              """
              m1
              m2
              """),
          arguments("SHOW_HEADER_IF_NOT_EMPTY without header and without messages shows nothing",
              protocol(
                  headerless(SHOW_HEADER_IF_NOT_EMPTY)),
              ""),
          arguments("SHOW_HEADER_IF_NOT_EMPTY without header and with 1 message is flattened",
              protocol(
                  headerless(SHOW_HEADER_IF_NOT_EMPTY,
                      info("m1"))),
              """
              m1
              """),
          arguments("SHOW_HEADER_IF_NOT_EMPTY without header and with 2 messages is flattened",
              protocol(
                  headerless(SHOW_HEADER_IF_NOT_EMPTY,
                      info("m1"),
                      info("m2"))),
              """
              m1
              m2
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY without header and without messages shows nothing",
              protocol(
                  headerless(FLATTEN_ON_SINGLE_ENTRY)),
              ""),
          arguments("FLATTEN_ON_SINGLE_ENTRY without header and with 1 message is flattened",
              protocol(
                  headerless(FLATTEN_ON_SINGLE_ENTRY,
                      info("m1"))),
              """
              m1
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY without header and with 2 messages is flattened",
              protocol(
                  headerless(FLATTEN_ON_SINGLE_ENTRY,
                      info("m1"),
                      info("m2"))),
              """
              m1
              m2
              """),

          // FLATTEN stays FLATTEN
          arguments("FLATTEN without header and without messages shows nothing",
              protocol(
                  headerless(FLATTEN)),
              ""),
          arguments("FLATTEN without header and with 1 message is flattened",
              protocol(
                  headerless(FLATTEN,
                      info("m1"))),
              """
              m1
              """),
          arguments("FLATTEN without header and with 2 messages is flattened",
              protocol(
                  headerless(FLATTEN,
                      info("m1"),
                      info("m2"))),
              """
              m1
              m2
              """),

          // SHOW_HEADER_ONLY becomes HIDDEN
          arguments("SHOW_HEADER_ONLY without header and without messages shows nothing",
              protocol(
                  headerless(SHOW_HEADER_ONLY)),
              ""),
          arguments("SHOW_HEADER_ONLY without header and with 1 message shows nothing",
              protocol(
                  headerless(SHOW_HEADER_ONLY,
                      info("m1"))),
              ""),
          arguments("SHOW_HEADER_ONLY without header and with 2 messages shows nothing",
              protocol(
                  headerless(SHOW_HEADER_ONLY,
                      info("m1"),
                      info("m2"))),
              ""),

          // HIDDEN stays HIDDEN
          arguments("HIDDEN without header and without messages shows nothing",
              protocol(
                  headerless(HIDDEN)),
              ""),
          arguments("HIDDEN without header and with 1 message shows nothing",
              protocol(
                  headerless(HIDDEN,
                      info("m1"))),
              ""),
          arguments("HIDDEN without header and with 2 messages shows nothing",
              protocol(
                  headerless(HIDDEN,
                      info("m1"),
                      info("m2"))),
              "")
      );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("singleGroupWithoutHeaderCases")
    @DisplayName("A group without header message is rendered according to its effective visibility")
    void singleGroupWithoutHeader(String description, List<Node> protocol, String expected) {
      assertRendering(any(), protocol, expected);
    }
  }




  /**
   * Tests the counting of the visible entries of a {@code FLATTEN_ON_SINGLE_ENTRY} group that contains subgroups.
   */
  @Nested
  @DisplayName("Subgroup in a FLATTEN_ON_SINGLE_ENTRY group")
  class SubgroupInFlattenOnSingleEntry
  {
    static Stream<Arguments> subgroupInFlattenOnSingleEntryCases()
    {
      return Stream.of(
          // subgroup with header and 1 message
          arguments("SHOW_HEADER_ALWAYS subgroup with 1 message is a single entry, so P is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(SHOW_HEADER_ALWAYS, "C",
                          info("c1")))),
              """
              [C]
                c1
              """),
          arguments("SHOW_HEADER_IF_NOT_EMPTY subgroup with 1 message is a single entry, so P is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(SHOW_HEADER_IF_NOT_EMPTY, "C",
                          info("c1")))),
              """
              [C]
                c1
              """),
          arguments("SHOW_HEADER_ONLY subgroup with 1 message is a single entry, so P is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(SHOW_HEADER_ONLY, "C",
                          info("c1")))),
              """
              [C]
              """),
          arguments("FLATTEN subgroup with 1 message contributes 1 entry, so P is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(FLATTEN, "C",
                          info("c1")))),
              """
              c1
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY subgroup with 1 message contributes 1 entry, so both are flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(FLATTEN_ON_SINGLE_ENTRY, "C",
                          info("c1")))),
              """
              c1
              """),
          arguments("HIDDEN subgroup with 1 message contributes nothing, so nothing is shown",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(HIDDEN, "C",
                          info("c1")))),
              ""),

          // subgroup with header and 2 messages
          arguments("SHOW_HEADER_ALWAYS subgroup with 2 messages is a single entry, so P is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(SHOW_HEADER_ALWAYS, "C",
                          info("c1"),
                          info("c2")))),
              """
              [C]
                c1
                c2
              """),
          arguments("SHOW_HEADER_IF_NOT_EMPTY subgroup with 2 messages is a single entry, so P is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(SHOW_HEADER_IF_NOT_EMPTY, "C",
                          info("c1"),
                          info("c2")))),
              """
              [C]
                c1
                c2
              """),
          arguments("SHOW_HEADER_ONLY subgroup with 2 messages is a single entry, so P is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(SHOW_HEADER_ONLY, "C",
                          info("c1"),
                          info("c2")))),
              """
              [C]
              """),
          arguments("FLATTEN subgroup with 2 messages contributes 2 entries, so P shows its header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(FLATTEN, "C",
                          info("c1"),
                          info("c2")))),
              """
              [P]
                c1
                c2
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY subgroup with 2 messages shows its header, so P is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(FLATTEN_ON_SINGLE_ENTRY, "C",
                          info("c1"),
                          info("c2")))),
              """
              [C]
                c1
                c2
              """),
          arguments("HIDDEN subgroup with 2 messages contributes nothing, so nothing is shown",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(HIDDEN, "C",
                          info("c1"),
                          info("c2")))),
              ""),

          // subgroup without header and 2 messages
          arguments("SHOW_HEADER_ALWAYS subgroup without header contributes its 2 messages, so P shows its header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      headerless(SHOW_HEADER_ALWAYS,
                          info("c1"),
                          info("c2")))),
              """
              [P]
                c1
                c2
              """),
          arguments("SHOW_HEADER_IF_NOT_EMPTY subgroup without header contributes its 2 messages, so P shows its header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      headerless(SHOW_HEADER_IF_NOT_EMPTY,
                          info("c1"),
                          info("c2")))),
              """
              [P]
                c1
                c2
              """),
          arguments("SHOW_HEADER_ONLY subgroup without header is hidden, so nothing is shown",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      headerless(SHOW_HEADER_ONLY,
                          info("c1"),
                          info("c2")))),
              ""),
          arguments("FLATTEN subgroup without header contributes its 2 messages, so P shows its header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      headerless(FLATTEN,
                          info("c1"),
                          info("c2")))),
              """
              [P]
                c1
                c2
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY subgroup without header contributes its 2 messages, so P shows its header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      headerless(FLATTEN_ON_SINGLE_ENTRY,
                          info("c1"),
                          info("c2")))),
              """
              [P]
                c1
                c2
              """),
          arguments("HIDDEN subgroup without header contributes nothing, so nothing is shown",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      headerless(HIDDEN,
                          info("c1"),
                          info("c2")))),
              ""),

          // subgroup without header and 1 message
          arguments("Subgroup without header and with 1 message contributes 1 entry, so P is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      headerless(SHOW_HEADER_IF_NOT_EMPTY,
                          info("c1")))),
              """
              c1
              """),
          arguments("Message and subgroup without header and with 1 message are 2 entries, so P shows its header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      info("m1"),
                      headerless(SHOW_HEADER_IF_NOT_EMPTY,
                          info("c1")))),
              """
              [P]
                m1
                c1
              """)
      );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("subgroupInFlattenOnSingleEntryCases")
    @DisplayName("A FLATTEN_ON_SINGLE_ENTRY group counts the visible entries directly below its header")
    void subgroupInFlattenOnSingleEntry(String description, List<Node> protocol, String expected) {
      assertRendering(any(), protocol, expected);
    }
  }




  /**
   * Tests the rendering of subgroups depending on the visibility of their parent group.
   */
  @Nested
  @DisplayName("Parent group visibility with subgroups")
  class ParentVisibility
  {
    static Stream<Arguments> parentVisibilityCases()
    {
      return Stream.of(
          // parent P with a message and a SHOW_HEADER_ALWAYS subgroup C
          arguments("SHOW_HEADER_ALWAYS parent shows message and subgroup below its header",
              protocol(
                  group(SHOW_HEADER_ALWAYS, "P",
                      info("m1"),
                      group(SHOW_HEADER_ALWAYS, "C",
                          info("c1")))),
              """
              [P]
                m1
                [C]
                  c1
              """),
          arguments("SHOW_HEADER_IF_NOT_EMPTY parent shows message and subgroup below its header",
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "P",
                      info("m1"),
                      group(SHOW_HEADER_ALWAYS, "C",
                          info("c1")))),
              """
              [P]
                m1
                [C]
                  c1
              """),
          arguments("SHOW_HEADER_ONLY parent hides message and subgroup",
              protocol(
                  group(SHOW_HEADER_ONLY, "P",
                      info("m1"),
                      group(SHOW_HEADER_ALWAYS, "C",
                          info("c1")))),
              """
              [P]
              """),
          arguments("FLATTEN parent shows message and subgroup at its own level",
              protocol(
                  group(FLATTEN, "P",
                      info("m1"),
                      group(SHOW_HEADER_ALWAYS, "C",
                          info("c1")))),
              """
              m1
              [C]
                c1
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY parent with message and subgroup (2 entries) shows its header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      info("m1"),
                      group(SHOW_HEADER_ALWAYS, "C",
                          info("c1")))),
              """
              [P]
                m1
                [C]
                  c1
              """),
          arguments("HIDDEN parent hides everything",
              protocol(
                  group(HIDDEN, "P",
                      info("m1"),
                      group(SHOW_HEADER_ALWAYS, "C",
                          info("c1")))),
              ""),

          // parent P with a HIDDEN subgroup C only
          arguments("SHOW_HEADER_ALWAYS parent with hidden subgroup shows its header only",
              protocol(
                  group(SHOW_HEADER_ALWAYS, "P",
                      group(HIDDEN, "C",
                          info("c1")))),
              """
              [P]
              """),
          arguments("SHOW_HEADER_IF_NOT_EMPTY parent with hidden subgroup is empty and shows nothing",
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "P",
                      group(HIDDEN, "C",
                          info("c1")))),
              ""),
          arguments("SHOW_HEADER_ONLY parent with hidden subgroup shows its header only",
              protocol(
                  group(SHOW_HEADER_ONLY, "P",
                      group(HIDDEN, "C",
                          info("c1")))),
              """
              [P]
              """),
          arguments("FLATTEN parent with hidden subgroup shows nothing",
              protocol(
                  group(FLATTEN, "P",
                      group(HIDDEN, "C",
                          info("c1")))),
              ""),
          arguments("FLATTEN_ON_SINGLE_ENTRY parent with hidden subgroup shows nothing",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(HIDDEN, "C",
                          info("c1")))),
              ""),
          arguments("HIDDEN parent with hidden subgroup shows nothing",
              protocol(
                  group(HIDDEN, "P",
                      group(HIDDEN, "C",
                          info("c1")))),
              ""),

          // parent P with a SHOW_HEADER_ONLY subgroup C only
          arguments("SHOW_HEADER_ALWAYS parent with header-only subgroup shows both headers",
              protocol(
                  group(SHOW_HEADER_ALWAYS, "P",
                      group(SHOW_HEADER_ONLY, "C",
                          info("c1")))),
              """
              [P]
                [C]
              """),
          arguments("SHOW_HEADER_IF_NOT_EMPTY parent with header-only subgroup is not empty and shows both headers",
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "P",
                      group(SHOW_HEADER_ONLY, "C",
                          info("c1")))),
              """
              [P]
                [C]
              """),
          arguments("SHOW_HEADER_ONLY parent with header-only subgroup shows its own header only",
              protocol(
                  group(SHOW_HEADER_ONLY, "P",
                      group(SHOW_HEADER_ONLY, "C",
                          info("c1")))),
              """
              [P]
              """),
          arguments("FLATTEN parent with header-only subgroup shows the subgroup header",
              protocol(
                  group(FLATTEN, "P",
                      group(SHOW_HEADER_ONLY, "C",
                          info("c1")))),
              """
              [C]
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY parent with header-only subgroup (1 entry) is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(SHOW_HEADER_ONLY, "C",
                          info("c1")))),
              """
              [C]
              """),
          arguments("HIDDEN parent with header-only subgroup shows nothing",
              protocol(
                  group(HIDDEN, "P",
                      group(SHOW_HEADER_ONLY, "C",
                          info("c1")))),
              "")
      );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("parentVisibilityCases")
    @DisplayName("The visibility of a parent group determines how its subgroups are rendered")
    void parentVisibility(String description, List<Node> protocol, String expected) {
      assertRendering(any(), protocol, expected);
    }
  }




  /**
   * Tests the resolution of the visibilities of deeply nested groups, from the innermost group outwards.
   */
  @Nested
  @DisplayName("Deeply nested groups")
  class DeepNesting
  {
    static Stream<Arguments> deepNestingCases()
    {
      return Stream.of(
          arguments("Chain of FLATTEN_ON_SINGLE_ENTRY groups with 1 message is flattened completely",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(FLATTEN_ON_SINGLE_ENTRY, "C",
                          group(FLATTEN_ON_SINGLE_ENTRY, "D",
                              info("d1"))))),
              """
              d1
              """),
          arguments("Chain of FLATTEN_ON_SINGLE_ENTRY groups with 2 messages shows only the innermost header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(FLATTEN_ON_SINGLE_ENTRY, "C",
                          group(FLATTEN_ON_SINGLE_ENTRY, "D",
                              info("d1"),
                              info("d2"))))),
              """
              [D]
                d1
                d2
              """),
          arguments("Nested headerless groups are transparent, their 2 messages count for P",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      headerless(FLATTEN,
                          headerless(SHOW_HEADER_IF_NOT_EMPTY,
                              info("d1"),
                              info("d2"))))),
              """
              [P]
                d1
                d2
              """),
          arguments("Two flattened subgroups with 1 message each are 2 entries for P",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(FLATTEN_ON_SINGLE_ENTRY, "C1",
                          info("a")),
                      group(FLATTEN_ON_SINGLE_ENTRY, "C2",
                          info("b")))),
              """
              [P]
                a
                b
              """),
          arguments("Message and subgroup with header are 2 entries for P",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      info("m1"),
                      group(FLATTEN_ON_SINGLE_ENTRY, "C",
                          info("c1"),
                          info("c2")))),
              """
              [P]
                m1
                [C]
                  c1
                  c2
              """),
          arguments("Subgroup counting a nested group with header as 1 entry decides on its own header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "P",
                      group(FLATTEN_ON_SINGLE_ENTRY, "C",
                          info("c1"),
                          group(FLATTEN_ON_SINGLE_ENTRY, "D",
                              info("d1"),
                              info("d2"))))),
              """
              [C]
                c1
                [D]
                  d1
                  d2
              """),
          arguments("Flattened groups between SHOW_HEADER_ALWAYS and a single message are transparent",
              protocol(
                  group(SHOW_HEADER_ALWAYS, "P",
                      group(FLATTEN, "C",
                          group(FLATTEN_ON_SINGLE_ENTRY, "D",
                              info("d1"))))),
              """
              [P]
                d1
              """),
          arguments("Groups at 3 levels with SHOW_HEADER_ALWAYS are indented per level",
              protocol(
                  group(SHOW_HEADER_ALWAYS, "P",
                      group(SHOW_HEADER_ALWAYS, "C",
                          group(SHOW_HEADER_ALWAYS, "D",
                              info("d1"))),
                      info("p1"))),
              """
              [P]
                [C]
                  [D]
                    d1
                p1
              """)
      );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("deepNestingCases")
    @DisplayName("Nested group visibilities are resolved from the innermost group outwards")
    void deepNesting(String description, List<Node> protocol, String expected) {
      assertRendering(any(), protocol, expected);
    }
  }




  /**
   * Tests the rendering of groups in place between the messages of their parent.
   */
  @Nested
  @DisplayName("Groups with sibling messages")
  class Siblings
  {
    static Stream<Arguments> siblingCases()
    {
      return Stream.of(
          arguments("FLATTEN_ON_SINGLE_ENTRY group with 1 message between messages is flattened",
              protocol(
                  info("m0"),
                  group(FLATTEN_ON_SINGLE_ENTRY, "G",
                      info("g1")),
                  info("m9")),
              """
              m0
              g1
              m9
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY group with 2 messages between messages shows its header",
              protocol(
                  info("m0"),
                  group(FLATTEN_ON_SINGLE_ENTRY, "G",
                      info("g1"),
                      info("g2")),
                  info("m9")),
              """
              m0
              [G]
                g1
                g2
              m9
              """),
          arguments("FLATTEN group between messages merges its messages into the protocol",
              protocol(
                  info("m0"),
                  group(FLATTEN, "G",
                      info("g1"),
                      info("g2")),
                  info("m9")),
              """
              m0
              g1
              g2
              m9
              """),
          arguments("HIDDEN group between messages is left out",
              protocol(
                  info("m0"),
                  group(HIDDEN, "G",
                      info("g1")),
                  info("m9")),
              """
              m0
              m9
              """),
          arguments("SHOW_HEADER_ONLY group between messages shows its header only",
              protocol(
                  info("m0"),
                  group(SHOW_HEADER_ONLY, "G",
                      info("g1")),
                  info("m9")),
              """
              m0
              [G]
              m9
              """)
      );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("siblingCases")
    @DisplayName("Groups are rendered in place between the messages of their parent")
    void siblings(String description, List<Node> protocol, String expected) {
      assertRendering(any(), protocol, expected);
    }
  }




  /**
   * Tests the visibility of groups when only messages accepted by a matcher count as visible entries.
   */
  @Nested
  @DisplayName("Groups filtered by a message matcher (warn and above)")
  class MatcherFiltering
  {
    static Stream<Arguments> matcherFilteringCases()
    {
      return Stream.of(
          arguments("FLATTEN_ON_SINGLE_ENTRY with 1 of 2 messages matching is flattened",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "G",
                      info("i1"),
                      warn("w1"))),
              """
              w1
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY with 2 of 3 messages matching shows its header",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "G",
                      warn("w1"),
                      info("i1"),
                      error("e1"))),
              """
              [G]
                w1
                e1
              """),
          arguments("Flattened subgroup contributes only its matching messages",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "G",
                      headerless(FLATTEN,
                          info("s1"),
                          warn("s2")),
                      warn("w1"))),
              """
              [G]
                s2
                w1
              """),
          arguments("Subgroup without matching messages does not count as an entry",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "G",
                      group(SHOW_HEADER_IF_NOT_EMPTY, "C",
                          info("c1")),
                      warn("w1"))),
              """
              w1
              """),
          arguments("SHOW_HEADER_ALWAYS subgroup counts as an entry even without matching messages",
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "G",
                      group(SHOW_HEADER_ALWAYS, "C",
                          info("c1")),
                      warn("w1"))),
              """
              [G]
                [C]
                w1
              """),
          arguments("SHOW_HEADER_IF_NOT_EMPTY without matching messages shows nothing",
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "G",
                      info("i1"))),
              ""),
          arguments("SHOW_HEADER_ALWAYS without matching messages shows the header only",
              protocol(
                  group(SHOW_HEADER_ALWAYS, "G",
                      info("i1"))),
              """
              [G]
              """),
          arguments("FLATTEN without matching messages shows nothing",
              protocol(
                  group(FLATTEN, "G",
                      info("i1"))),
              "")
      );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("matcherFilteringCases")
    @DisplayName("Only messages accepted by the matcher count as visible entries")
    void matcherFiltering(String description, List<Node> protocol, String expected) {
      assertRendering(isWarn(), protocol, expected);
    }
  }


  /**
   * Tests the visibility of groups for matchers with an upper level bound, combined with the level limits of groups. A
   * message is matched with its level, capped by the lowest level limit of all groups containing it.
   */
  @Nested
  @DisplayName("Groups filtered by a matcher with an upper level bound")
  class UpperBoundedMatcherFiltering
  {
    static Stream<Arguments> upperBoundedMatcherCases()
    {
      final var debugToInfo = between(DEBUG, INFO);
      final var belowWarn = not(isWarn());

      return Stream.of(
          arguments("ERROR message in a flattened subgroup is not matched", debugToInfo,
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "A",
                      info("a1"),
                      headerless(FLATTEN,
                          debug("b1"),
                          error("b2")))),
              """
              [A]
                a1
                b1
              """),
          arguments("ERROR message in a subgroup with header is not matched", debugToInfo,
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "A",
                      info("a1"),
                      group(SHOW_HEADER_IF_NOT_EMPTY, "B",
                          debug("b1"),
                          error("b2")))),
              """
              [A]
                a1
                [B]
                  b1
              """),
          arguments("Subgroup with ERROR messages only is not shown", debugToInfo,
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "A",
                      info("a1"),
                      group(SHOW_HEADER_IF_NOT_EMPTY, "B",
                          error("b1")))),
              """
              [A]
                a1
              """),
          arguments("ERROR message in a flattened subgroup is not matched by a negated matcher", belowWarn,
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "A",
                      info("a1"),
                      headerless(FLATTEN,
                          error("b1")))),
              """
              [A]
                a1
              """),
          arguments("Level limit INFO of a subgroup caps its ERROR message", debugToInfo,
              protocol(
                  group(SHOW_HEADER_IF_NOT_EMPTY, "A",
                      info("a1"),
                      limited(INFO, headerless(FLATTEN,
                          debug("b1"),
                          error("b2"))))),
              """
              [A]
                a1
                b1
                b2
              """),
          arguments("Level limit INFO of a group caps the messages of its subgroups", debugToInfo,
              protocol(
                  limited(INFO, group(SHOW_HEADER_IF_NOT_EMPTY, "A",
                      warn("a1"),
                      group(SHOW_HEADER_IF_NOT_EMPTY, "B",
                          error("b1"))))),
              """
              [A]
                a1
                [B]
                  b1
              """),
          arguments("Level limit INFO of a group applies across several nesting levels", debugToInfo,
              protocol(
                  limited(INFO, group(SHOW_HEADER_IF_NOT_EMPTY, "A",
                      group(SHOW_HEADER_IF_NOT_EMPTY, "B",
                          headerless(FLATTEN,
                              error("c1")))))),
              """
              [A]
                [B]
                  c1
              """),
          arguments("Level limit WARN of a group caps ERROR to WARN, which is still not matched", debugToInfo,
              protocol(
                  limited(WARN, group(SHOW_HEADER_IF_NOT_EMPTY, "A",
                      info("a1"),
                      group(SHOW_HEADER_IF_NOT_EMPTY, "B",
                          error("b1"))))),
              """
              [A]
                a1
              """),
          arguments("Lower level limit of a subgroup applies within the level limit of its group", debugToInfo,
              protocol(
                  limited(WARN, group(SHOW_HEADER_IF_NOT_EMPTY, "A",
                      info("a1"),
                      limited(INFO, group(SHOW_HEADER_IF_NOT_EMPTY, "B",
                          error("b1")))))),
              """
              [A]
                a1
                [B]
                  b1
              """),
          arguments("Higher level limit of a subgroup does not raise the level limit of its group", debugToInfo,
              protocol(
                  limited(INFO, group(SHOW_HEADER_IF_NOT_EMPTY, "A",
                      info("a1"),
                      limited(ERROR, group(SHOW_HEADER_IF_NOT_EMPTY, "B",
                          error("b1")))))),
              """
              [A]
                a1
                [B]
                  b1
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY without level limit counts the INFO message only", debugToInfo,
              protocol(
                  group(FLATTEN_ON_SINGLE_ENTRY, "A",
                      info("a1"),
                      error("a2"))),
              """
              a1
              """),
          arguments("FLATTEN_ON_SINGLE_ENTRY with level limit INFO counts the capped ERROR message", debugToInfo,
              protocol(
                  limited(INFO, group(FLATTEN_ON_SINGLE_ENTRY, "A",
                      info("a1"),
                      error("a2")))),
              """
              [A]
                a1
                a2
              """)
      );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("upperBoundedMatcherCases")
    @DisplayName("Messages are matched with their level, capped by the level limits of the enclosing groups")
    void upperBoundedMatcherFiltering(String description, MessageMatcher matcher, List<Node> protocol,
                                      String expected) {
      assertRendering(matcher, protocol, expected);
    }
  }




  //
  // protocol structure
  //


  static @NotNull List<Node> protocol(@NotNull Node... entries) {
    return List.of(entries);
  }


  @Contract(value = "_, _, _ -> new", pure = true)
  static @NotNull Group group(@NotNull Visibility visibility, @NotNull String header, @NotNull Node... entries) {
    return new Group(visibility, header, HIGHEST, List.of(entries));
  }


  @Contract(value = "_, _ -> new", pure = true)
  static @NotNull Group headerless(@NotNull Visibility visibility, @NotNull Node... entries) {
    return new Group(visibility, null, HIGHEST, List.of(entries));
  }


  @Contract(value = "_, _ -> new", pure = true)
  static @NotNull Group limited(@NotNull Level levelLimit, @NotNull Group group) {
    return new Group(group.visibility(), group.header(), levelLimit, group.entries());
  }


  @Contract(value = "_ -> new", pure = true)
  static @NotNull Message debug(@NotNull String text) {
    return new Message(DEBUG, text);
  }


  @Contract(value = "_ -> new", pure = true)
  static @NotNull Message info(@NotNull String text) {
    return new Message(INFO, text);
  }


  @Contract(value = "_ -> new", pure = true)
  static @NotNull Message warn(@NotNull String text) {
    return new Message(WARN, text);
  }


  @Contract(value = "_ -> new", pure = true)
  static @NotNull Message error(@NotNull String text) {
    return new Message(ERROR, text);
  }




  //
  // assertions
  //

  /**
   * Builds the protocol from {@code structure}, formats it using {@code matcher} and compares the result with
   * {@code expected}. In addition, the query API is checked against the rendering (see class documentation).
   */
  private static void assertRendering(@NotNull MessageMatcher matcher, @NotNull List<Node> structure,
                                      @NotNull String expected)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final var createdGroups = new ArrayList<CreatedGroup>();

    for(var node: structure)
      build(protocol, node, true, createdGroups);

    final var rendering = protocol.format(new StructureFormatter(), matcher);

    assertEquals(expected, rendering, "rendering");
    assertEquals(lineCount(rendering), protocol.getVisibleEntryCount(matcher), "protocol visible entry count");

    for(var createdGroup: createdGroups)
    {
      final var group = createdGroup.group();
      final var groupName = createdGroup.header() == null ? "headerless group" : "group " + createdGroup.header();

      assertEquals(lineCount(group.format(new StructureFormatter(), matcher)), group.getVisibleEntryCount(matcher),
          groupName + " visible entry count");

      // a header can only be checked against the rendering if the group is rendered as it would be on its own: no
      // ancestor suppresses the group's entries and no ancestor limits their level
      if (createdGroup.header() != null && createdGroup.rendersAsStandalone())
      {
        assertEquals(rendering.lines().anyMatch(line -> line.trim().equals('[' + createdGroup.header() + ']')),
            group.isHeaderVisible(matcher), groupName + " header visibility");
      }
    }
  }


  private static void build(@NotNull Protocol<String> protocol, @NotNull Node node, boolean rendersAsStandalone,
                            @NotNull List<CreatedGroup> createdGroups)
  {
    switch(node)
    {
      case Message message -> protocol.add(message.level()).message(message.text());

      case Group group -> {
        final var protocolGroup = protocol.createGroup()
            .setVisibility(group.visibility())
            .setLevelLimit(group.levelLimit());
        if (group.header() != null)
          protocolGroup.setGroupMessage(group.header());

        createdGroups.add(new CreatedGroup(protocolGroup, group.header(), rendersAsStandalone));

        final var entriesRenderAsStandalone = rendersAsStandalone &&
            protocolGroup.getEffectiveVisibility().isShowEntries() &&
            Level.equals(group.levelLimit(), HIGHEST);
        for(var entry: group.entries())
          build(protocolGroup, entry, entriesRenderAsStandalone, createdGroups);
      }
    }
  }


  @Contract(pure = true)
  private static int lineCount(@NotNull String rendering) {
    return (int)rendering.lines().filter(line -> !line.isBlank()).count();
  }




  private record CreatedGroup(@NotNull ProtocolGroup<String> group, String header, boolean rendersAsStandalone) {}




  /**
   * Renders one line per visible entry, indented by 2 spaces per depth. Group headers are rendered as
   * {@code [header]}. While formatting, the message count reported by each {@link GroupStartEntry} is compared with
   * the number of entries actually rendered directly below the group header.
   */
  private static final class StructureFormatter implements ProtocolFormatter<String,String>
  {
    private final StringBuilder text = new StringBuilder();
    private final Deque<int[]> openGroups = new ArrayDeque<>();  // { depth, expected count, actual count }


    @Override
    public void init(@NotNull ProtocolFactory<String> factory, @NotNull MessageMatcher matcher,
                     int estimatedGroupDepth)
    {
      text.setLength(0);
      openGroups.clear();
    }


    @Override
    public void message(@NotNull MessageEntry<String> message)
    {
      countChildEntry(message.getDepth());
      line(message.getDepth(), message.isGroupMessage() ? '[' + message.getMessage() + ']' : message.getMessage());
    }


    @Override
    public void groupStart(@NotNull GroupStartEntry<String> group)
    {
      countChildEntry(group.getDepth() - 1);
      line(group.getDepth() - 1, '[' + group.getGroupMessage().getMessage() + ']');
      openGroups.push(new int[] { group.getDepth(), group.getMessageCount(), 0 });
    }


    @Override
    public void groupEnd(@NotNull GroupEndEntry<String> groupEnd)
    {
      final var group = openGroups.pop();
      assertEquals(group[1], group[2], "message count of group at depth " + group[0]);
    }


    @Override
    public @NotNull String getResult() {
      return text.toString();
    }


    private void countChildEntry(int depth)
    {
      final var group = openGroups.peek();
      if (group != null && group[0] == depth)
        group[2]++;
    }


    private void line(int depth, @NotNull String content) {
      text.repeat("  ", depth).append(content).append('\n');
    }
  }




  sealed interface Node permits Message, Group {
  }




  record Message(@NotNull Level level, @NotNull String text) implements Node
  {
    @Override
    public @NotNull String toString() {
      return text;
    }
  }




  record Group(@NotNull Visibility visibility, String header, @NotNull Level levelLimit, @NotNull List<Node> entries)
      implements Node
  {
    @Override
    public @NotNull String toString()
    {
      return (header == null ? "headerless" : header) + '(' + visibility +
          (Level.equals(levelLimit, HIGHEST) ? "" : ",limit=" + levelLimit) + ')' + entries;
    }
  }
}
