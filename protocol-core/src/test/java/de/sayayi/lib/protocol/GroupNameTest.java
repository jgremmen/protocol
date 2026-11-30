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

import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the uniqueness of group names across a protocol structure.
 * <p>
 * The fixture is the following protocol structure:
 * <pre>
 *   root
 *   └── group "a"
 *       └── group "existing"
 * </pre>
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Group names")
class GroupNameTest
{
  private Protocol<String> root;
  private ProtocolGroup<String> groupA;
  private ProtocolGroup<String> groupExisting;


  @BeforeEach
  void createFixture()
  {
    root = StringProtocolFactory.createPlainTextFactory().createProtocol();
    groupA = root.createGroup("a");
    groupExisting = groupA.createGroup("existing");
  }


  static Stream<Arguments> duplicateNameCreators()
  {
    return Stream.of(
        creator("root.createGroup(name)",
            t -> t.root, (t, name) -> t.root.createGroup(name)),
        creator("group.createGroup(name) in the parent of the existing group",
            t -> t.groupA, (t, name) -> t.groupA.createGroup(name)),
        creator("group.createGroup(name) in the existing group itself",
            t -> t.groupExisting, (t, name) -> t.groupExisting.createGroup(name)),
        creator("createGroup(name) on the parameter builder of a root message",
            t -> t.root, (t, name) -> t.root.info().message("m").createGroup(name)),
        creator("createGroup(name) on the parameter builder of a group message",
            t -> t.groupA, (t, name) -> t.groupA.info().message("m").createGroup(name)),
        creator("createGroup(name) on the parameter builder of a group header message",
            t -> t.groupA, (t, name) -> t.groupA.setGroupMessage("header").createGroup(name))
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("duplicateNameCreators")
  @DisplayName("Creating a group with a duplicate name throws and adds no group")
  void duplicateNameAddsNoGroup(String description, Function<GroupNameTest,Protocol<String>> target,
                                GroupCreator creator)
  {
    final var protocol = target.apply(this);
    final var groupCountBefore = groupCount(protocol);

    final var ex = assertThrows(ProtocolException.class, () -> creator.create(this, "existing"));

    assertEquals("group name 'existing' must be unique", ex.getMessage());
    assertEquals(groupCountBefore, groupCount(protocol), "number of groups in " + protocol);
    assertSame(groupExisting, root.getGroupByName("existing").orElseThrow());
  }


  @Test
  @DisplayName("Creating a group with a unique name adds a group with that name")
  void uniqueNameAddsGroup()
  {
    final var group = groupA.createGroup("new");

    assertEquals("new", group.getName());
    assertSame(group, root.getGroupByName("new").orElseThrow());
    assertEquals(2, groupCount(groupA));
  }


  static Stream<String> emptyNames() {
    return Stream.of(null, "");
  }

  @ParameterizedTest(name = "name = \"{0}\"")
  @MethodSource("emptyNames")
  @DisplayName("Groups without name can be created multiple times")
  void groupsWithoutNameAreNotUnique(String name)
  {
    final var group1 = root.createGroup(name);
    final var group2 = root.createGroup(name);

    assertNull(group1.getName());
    assertNull(group2.getName());
    assertEquals(3, groupCount(root));
  }


  @Test
  @DisplayName("Renaming a group to a duplicate name throws and keeps the previous name")
  void renameToDuplicateNameKeepsName()
  {
    final var group = root.createGroup("b");

    assertThrows(ProtocolException.class, () -> group.setName("existing"));
    assertEquals("b", group.getName());
  }


  @Test
  @DisplayName("Setting the current name of a group again is allowed")
  void setSameNameAgain() {
    assertSame(groupExisting, groupExisting.setName("existing"));
  }


  private static int groupCount(@NotNull Protocol<String> protocol)
  {
    var count = 0;

    for(var iterator = protocol.groupIterator(); iterator.hasNext(); iterator.next())
      count++;

    return count;
  }


  private static Arguments creator(String description, Function<GroupNameTest,Protocol<String>> target,
                                   GroupCreator creator) {
    return arguments(description, target, creator);
  }


  @FunctionalInterface
  interface GroupCreator {
    void create(@NotNull GroupNameTest test, @NotNull String name);
  }
}
