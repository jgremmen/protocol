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
package de.sayayi.lib.protocol.matcher;

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.util.HashMap;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that matchers created with equal arguments are equal and have equal hash codes, and that matchers created with
 * different arguments are not equal.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Matcher equality")
class MatcherEqualityTest
{
  private static final Level LEVEL_250 = () -> 250;
  private static final Level OTHER_LEVEL_250 = () -> 250;
  private static final Level LEVEL_300 = () -> 300;
  private static final Level INFO_SEVERITY = INFO::severity;
  private static final TagSelector SELECTOR = tagNames -> true;


  static Stream<Arguments> equalMatchers()
  {
    final var protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    return Stream.of(
        equal("hasThrowable(type)", () -> hasThrowable(IOException.class)),
        equal("hasTag(name)", () -> hasTag("a")),
        equal("hasAnyOf(names)", () -> hasAnyOf("a", "b")),
        equal("hasAllOf(names)", () -> hasAllOf("a", "b")),
        equal("hasNoneOf(names)", () -> hasNoneOf("a", "b")),
        equal("hasParam(name)", () -> hasParam("p")),
        equal("hasParamValue(name)", () -> hasParamValue("p")),
        equal("hasParamValue(name, value)", () -> hasParamValue("p", 42)),
        equal("hasParamValue(name, null)", () -> hasParamValue("p", null)),
        equal("between(low, high)", () -> between(INFO, ERROR)),
        equal("hasMessage(id)", () -> hasMessage("msg")),
        equal("inGroup(name)", () -> inGroup("g")),
        equal("inGroupRegex(regex)", () -> inGroupRegex("g.*")),
        equal("inProtocol(protocol)", () -> inProtocol(protocol)),
        equal("not(matcher)", () -> not(hasTag("a"))),
        equal("and(matcher)", () -> hasTag("a").and(hasParam("p"))),
        equal("or(matcher)", () -> hasTag("a").or(hasParam("p"))),
        equal("hasTag(name).asTagSelector()", () -> hasTag("a").asTagSelector()),
        equal("tagSelector.asMessageMatcher()", SELECTOR::asMessageMatcher),
        arguments("is(level) with different level instances of equal severity", is(LEVEL_250), is(OTHER_LEVEL_250)),
        arguments("is(level) with a custom level and a shared level of equal severity", is(INFO_SEVERITY), isInfo()),
        arguments("between(low, high) with different level instances of equal severity",
            between(LEVEL_250, ERROR), between(OTHER_LEVEL_250, ERROR)),
        arguments("hasAnyOf(names) in a different order", hasAnyOf("a", "b"), hasAnyOf("b", "a"))
    );
  }


  private static Arguments equal(String description, Supplier<Object> factory)
  {
    final var first = factory.get();
    final var second = factory.get();

    return arguments(description, first, second);
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("equalMatchers")
  @DisplayName("Matchers created with equal arguments are equal and have equal hash codes")
  void equalMatcher(String description, Object first, Object second)
  {
    assertEquals(first, second);
    assertEquals(second, first);
    assertEquals(first.hashCode(), second.hashCode());
  }


  static Stream<Arguments> differentMatchers()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();

    return Stream.of(
        arguments("hasThrowable(type)", hasThrowable(IOException.class), hasThrowable(RuntimeException.class)),
        arguments("hasTag(name)", hasTag("a"), hasTag("b")),
        arguments("hasParam(name)", hasParam("p"), hasParam("q")),
        arguments("hasParam(name) vs. hasParamValue(name)", hasParam("p"), hasParamValue("p")),
        arguments("hasParamValue(name) vs. hasParamValue(name, null)", hasParamValue("p"), hasParamValue("p", null)),
        arguments("hasParamValue(name, value)", hasParamValue("p", 1), hasParamValue("p", 2)),
        arguments("between(low, high) with different low levels", between(INFO, ERROR), between(WARN, ERROR)),
        arguments("between(low, high) with different high levels", between(INFO, WARN), between(INFO, ERROR)),
        arguments("is(level) with different severities", is(LEVEL_250), is(LEVEL_300)),
        arguments("hasMessage(id)", hasMessage("m1"), hasMessage("m2")),
        arguments("hasMessage(id) vs. hasTag(name)", hasMessage("a"), hasTag("a")),
        arguments("inGroup(name)", inGroup("g"), inGroup("h")),
        arguments("inGroup(name) vs. inGroupRegex(regex)", inGroup("g"), inGroupRegex("g")),
        arguments("inGroupRegex(regex)", inGroupRegex("g.*"), inGroupRegex("h.*")),
        arguments("inProtocol(protocol)", inProtocol(factory.createProtocol()), inProtocol(factory.createProtocol())),
        arguments("hasTag(name).asTagSelector()", hasTag("a").asTagSelector(), hasTag("b").asTagSelector())
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("differentMatchers")
  @DisplayName("Matchers created with different arguments are not equal")
  void differentMatcher(String description, Object first, Object second)
  {
    assertNotEquals(first, second);
    assertNotEquals(second, first);
  }


  @Test
  @DisplayName("Conjunctions eliminate equal matchers")
  void conjunctionEliminatesDuplicates()
  {
    assertEquals(hasTag("a"), hasTag("a").and(hasTag("a")));
    assertEquals(hasTag("a").and(hasParam("p")), hasTag("a").and(hasParam("p")).and(hasTag("a")));
  }


  @Test
  @DisplayName("Disjunctions eliminate equal matchers")
  void disjunctionEliminatesDuplicates()
  {
    assertEquals(hasTag("a"), hasTag("a").or(hasTag("a")));
    assertEquals(hasTag("a").or(hasParam("p")), hasTag("a").or(hasParam("p")).or(hasTag("a")));
  }


  @Test
  @DisplayName("Tag selectors created from equal matchers are usable as map keys")
  void tagSelectorAsMapKey()
  {
    final var map = new HashMap<TagSelector,String>();

    map.put(hasTag("a").asTagSelector(), "first");
    map.put(hasTag("a").asTagSelector(), "second");

    assertEquals(1, map.size());
    assertEquals("second", map.get(hasTag("a").asTagSelector()));
  }


  @Test
  @DisplayName("Converting between tag selector and message matcher returns the original instance")
  void tagSelectorRoundTrip()
  {
    final var matcher = hasTag("a");
    final var selector = matcher.asTagSelector();

    assertSame(matcher, selector.asMessageMatcher());
    assertNotSame(matcher, selector);
  }


  @Test
  @DisplayName("The string representation of the record matchers is unchanged")
  void toStringUnchanged()
  {
    assertEquals("throwable(java.io.IOException)", hasThrowable(IOException.class).toString());
    assertEquals("tag(a)", hasTag("a").toString());
    assertEquals("has-param(p)", hasParam("p").toString());
    assertEquals("has-param-value(p)", hasParamValue("p").toString());
    assertEquals("has-param-value(p,42)", hasParamValue("p", 42).toString());
    assertEquals("between(INFO,ERROR)", between(INFO, ERROR).toString());
    assertEquals("message(m)", hasMessage("m").toString());
    assertEquals("in-group('g')", inGroup("g").toString());
    assertEquals("in-group-regex('g.*')", inGroupRegex("g.*").toString());
    assertEquals("tag(a)", hasTag("a").asTagSelector().toString());
  }
}
