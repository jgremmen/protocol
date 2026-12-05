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

import de.sayayi.lib.protocol.ProtocolFactory.MessageProcessor;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that the public entry points validate their arguments consistently, independent of the
 * protocol structure, and report invalid arguments with a descriptive message.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Argument validation")
class ArgumentValidationTest
{
  private static final Consumer<ProtocolGroup<String>> NO_ACTION = group -> {};
  private static final TagSelector A = MessageMatchers.hasTag("a").asTagSelector();


  private static Protocol<String> createProtocol() {
    return StringProtocolFactory.createPlainTextFactory().createProtocol();
  }


  static Stream<Arguments> protocolStructures()
  {
    return Stream.of(
        arguments("root without groups", (Function<Protocol<String>,Protocol<String>>)root -> root),
        arguments("root with a named group", (Function<Protocol<String>,Protocol<String>>)root -> {
          root.createGroup("a");
          return root;
        }),
        arguments("group without groups", (Function<Protocol<String>,Protocol<String>>)Protocol::createGroup),
        arguments("group with a named group", (Function<Protocol<String>,Protocol<String>>)root -> {
          final var group = root.createGroup();
          group.createGroup("a");
          return group;
        })
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("protocolStructures")
  @DisplayName("forEachGroupByRegex rejects an empty regex")
  void forEachGroupByRegexEmpty(String description, Function<Protocol<String>,Protocol<String>> structure)
  {
    final var protocol = structure.apply(createProtocol());

    assertEquals("regex must not be empty",
        assertThrowsExactly(ProtocolException.class,
            () -> protocol.forEachGroupByRegex("", NO_ACTION)).getMessage());
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("protocolStructures")
  @DisplayName("forEachGroupByRegex rejects a null regex")
  void forEachGroupByRegexNullRegex(String description, Function<Protocol<String>,Protocol<String>> structure)
  {
    final var protocol = structure.apply(createProtocol());

    //noinspection DataFlowIssue
    assertEquals("regex must not be null",
        assertThrowsExactly(NullPointerException.class,
            () -> protocol.forEachGroupByRegex(null, NO_ACTION)).getMessage());
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("protocolStructures")
  @DisplayName("forEachGroupByRegex rejects a null action")
  void forEachGroupByRegexNullAction(String description, Function<Protocol<String>,Protocol<String>> structure)
  {
    final var protocol = structure.apply(createProtocol());

    //noinspection DataFlowIssue
    assertEquals("action must not be null",
        assertThrowsExactly(NullPointerException.class,
            () -> protocol.forEachGroupByRegex("a", null)).getMessage());
  }


  @Test
  @DisplayName("forEachGroupByRegex visits all matching descendant groups")
  void forEachGroupByRegexMatches()
  {
    final var root = createProtocol();
    final var a = root.createGroup("a1");
    final var b = a.createGroup("b");
    final var a2 = b.createGroup("a2");
    final var visited = new ArrayList<String>();

    root.forEachGroupByRegex("a\\d", group -> visited.add(group.getName()));

    assertEquals(List.of("a2", "a1"), visited);
  }


  static Stream<Arguments> invalidTargetTagNames()
  {
    return Stream.of(
        arguments("to(null)", (Consumer<Protocol<String>>)p -> p.propagate(A).to((String)null),
            NullPointerException.class, "targetTagName must not be null"),
        arguments("to(\"\")", (Consumer<Protocol<String>>)p -> p.propagate(A).to(""),
            IllegalArgumentException.class, "targetTagName must not be empty"),
        arguments("to((String[])null)",
            (Consumer<Protocol<String>>)p -> p.propagate(A).to((String[])null),
            NullPointerException.class, "targetTagNames must not be null"),
        arguments("to() without tag names", (Consumer<Protocol<String>>)p -> p.propagate(A).to(),
            IllegalArgumentException.class, "targetTagNames must not be empty"),
        arguments("to(\"b\", \"\")",
            (Consumer<Protocol<String>>)p -> p.propagate(A).to("b", ""),
            IllegalArgumentException.class, "targetTagName must not be empty"),
        arguments("to(\"b\", null)",
            (Consumer<Protocol<String>>)p -> p.propagate(A).to("b", null),
            NullPointerException.class, "targetTagName must not be null"),
        arguments("to(\"\") on a group",
            (Consumer<Protocol<String>>)p -> p.createGroup().propagate(A).to(""),
            IllegalArgumentException.class, "targetTagName must not be empty")
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidTargetTagNames")
  @DisplayName("Tag propagation rejects null and empty target tag names")
  void invalidTargetTagName(String description, Consumer<Protocol<String>> propagation,
                            Class<? extends RuntimeException> exceptionType, String message)
  {
    final var protocol = createProtocol();

    assertEquals(message,
        assertThrowsExactly(exceptionType, () -> propagation.accept(protocol)).getMessage());
  }


  @Test
  @DisplayName("An invalid target tag name does not leave a partially registered propagation rule")
  void invalidTargetTagNameIsAtomic()
  {
    final var protocol = createProtocol();

    assertThrowsExactly(IllegalArgumentException.class,
        () -> protocol.propagate(A).to("b", ""));

    protocol.info().forTag("a").message("msg");

    assertEquals(1, protocol.getVisibleEntryCount(MessageMatchers.hasTag("a")));
    assertEquals(0, protocol.getVisibleEntryCount(MessageMatchers.hasTag("b")));
  }


  static Stream<Arguments> nullTagSelectorPropagations()
  {
    return Stream.of(
        arguments("protocol", (Consumer<Protocol<String>>)p -> p.propagate((TagSelector)null)),
        arguments("group", (Consumer<Protocol<String>>)p -> p.createGroup().propagate((TagSelector)null)),
        arguments("message parameter builder",
            (Consumer<Protocol<String>>)p -> p.info().message("msg").propagate((TagSelector)null))
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("nullTagSelectorPropagations")
  @DisplayName("Tag propagation rejects a null tag selector and leaves the protocol usable")
  void nullTagSelector(String description, Consumer<Protocol<String>> propagation)
  {
    final var protocol = createProtocol();

    assertEquals("tagSelector must not be null",
        assertThrowsExactly(NullPointerException.class, () -> propagation.accept(protocol)).getMessage());

    // no propagation rule has been registered, so messages can still be added to the protocol and its groups
    protocol.info().forTag("a").message("root");
    protocol.createGroup().info().forTag("a").message("group");

    assertEquals(2, protocol.getVisibleEntryCount(MessageMatchers.hasTag("a")));
  }


  @Test
  @DisplayName("withMessage(null) is rejected before the message processor is invoked")
  void withMessageNull()
  {
    final var processor = new MessageProcessor<String>() {
      @Override
      public @NotNull MessageWithId<String> processMessage(@NotNull String message) {
        return fail("processMessage must not be invoked");
      }

      @Override
      public @NotNull String getIdFromMessage(@NotNull String message) {
        return fail("getIdFromMessage must not be invoked");
      }
    };
    final var protocol = new GenericProtocolFactory<>(processor,
        StringProtocolFactory.createPlainTextFactory().getMessageFormatter()).createProtocol();

    //noinspection DataFlowIssue
    assertEquals("message must not be null",
        assertThrowsExactly(NullPointerException.class, () -> protocol.add(INFO).withMessage(null))
            .getMessage());
  }


  static Stream<Arguments> nullMatcherArguments()
  {
    return Stream.of(
        arguments("not(null)", "matcher", (Executable)() -> MessageMatchers.not(null)),
        arguments("hasThrowable(null)", "type", (Executable)() -> MessageMatchers.hasThrowable(null)),
        arguments("hasTag(null)", "tagName", (Executable)() -> MessageMatchers.hasTag(null)),
        arguments("hasAnyOf((Collection)null)", "tagNames",
            (Executable)() -> MessageMatchers.hasAnyOf((List<String>)null)),
        arguments("hasAnyOf((String[])null)", "tagNames",
            (Executable)() -> MessageMatchers.hasAnyOf((String[])null)),
        arguments("hasAllOf((Collection)null)", "tagNames",
            (Executable)() -> MessageMatchers.hasAllOf((List<String>)null)),
        arguments("hasAllOf((String[])null)", "tagNames",
            (Executable)() -> MessageMatchers.hasAllOf((String[])null)),
        arguments("hasNoneOf((Collection)null)", "tagNames",
            (Executable)() -> MessageMatchers.hasNoneOf((List<String>)null)),
        arguments("hasNoneOf((String[])null)", "tagNames",
            (Executable)() -> MessageMatchers.hasNoneOf((String[])null)),
        arguments("is((TagSelector)null)", "tagSelector",
            (Executable)() -> MessageMatchers.is((TagSelector)null)),
        arguments("hasParam(null)", "parameterName", (Executable)() -> MessageMatchers.hasParam(null)),
        arguments("hasParamValue(null)", "parameterName", (Executable)() -> MessageMatchers.hasParamValue(null)),
        arguments("hasParamValue(null, value)", "parameterName",
            (Executable)() -> MessageMatchers.hasParamValue(null, 1)),
        arguments("is((Level)null)", "level", (Executable)() -> MessageMatchers.is((Level)null)),
        arguments("between(null, ERROR)", "levelLow", (Executable)() -> MessageMatchers.between(null, Level.Shared.ERROR)),
        arguments("between(INFO, null)", "levelHigh", (Executable)() -> MessageMatchers.between(INFO, null)),
        arguments("hasMessage(null)", "messageId", (Executable)() -> MessageMatchers.hasMessage(null)),
        arguments("inGroup(null)", "groupName", (Executable)() -> MessageMatchers.inGroup(null)),
        arguments("inGroupRegex(null)", "groupNameRegex", (Executable)() -> MessageMatchers.inGroupRegex(null)),
        arguments("inProtocol(null)", "protocol", (Executable)() -> MessageMatchers.inProtocol(null))
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("nullMatcherArguments")
  @DisplayName("Message matcher factories reject null arguments with a descriptive message")
  void nullMatcherArgument(String description, String parameterName, Executable factory)
  {
    assertEquals(parameterName + " must not be null",
        assertThrowsExactly(NullPointerException.class, factory).getMessage());
  }


  static Stream<Arguments> nullTagNameElements()
  {
    final var tagNames = Arrays.asList("a", null);

    return Stream.of(
        arguments("hasAnyOf(Collection)", (Executable)() -> MessageMatchers.hasAnyOf(tagNames)),
        arguments("hasAnyOf(String...)", (Executable)() -> MessageMatchers.hasAnyOf("a", null)),
        arguments("hasAllOf(Collection)", (Executable)() -> MessageMatchers.hasAllOf(tagNames)),
        arguments("hasAllOf(String...)", (Executable)() -> MessageMatchers.hasAllOf("a", null)),
        arguments("hasNoneOf(Collection)", (Executable)() -> MessageMatchers.hasNoneOf(tagNames)),
        arguments("hasNoneOf(String...)", (Executable)() -> MessageMatchers.hasNoneOf("a", null))
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("nullTagNameElements")
  @DisplayName("Tag list matcher factories reject null tag names with a descriptive message")
  void nullTagNameElement(String description, Executable factory)
  {
    assertEquals("tagNames must not contain null",
        assertThrowsExactly(NullPointerException.class, factory).getMessage());
  }
}
