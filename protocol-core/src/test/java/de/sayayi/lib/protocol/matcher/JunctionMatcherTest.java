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

import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.ProtocolFactory.DEFAULT_TAG_NAME;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests how combined matchers match messages and how tag selectors derived from matchers select tag sets.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Combined matchers and tag selectors")
class JunctionMatcherTest
{
  static Stream<Arguments> junctionCases()
  {
    return Stream.of(
        arguments(hasThrowable().and(isError()).and(hasMessage("ID")), true),
        arguments(hasThrowable().and(hasMessage("other")), false),
        arguments(hasThrowable().or(hasMessage("other")), true),
        arguments(hasThrowable(IllegalStateException.class).or(hasMessage("other")), false),
        arguments(not(hasThrowable()), false),
        arguments(not(hasMessage("other")), true)
    );
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("junctionCases")
  @DisplayName("and/or/not combine the results of their operands for an error message 'ID' with a throwable")
  void junction(MessageMatcher matcher, boolean expected)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.error(new NullPointerException()).message("ID");

    assertEquals(expected, protocol.matches(matcher));
  }


  static Stream<Arguments> tagSelectorCases()
  {
    return Stream.of(
        arguments(any(), List.of("test"), true),
        arguments(none(), List.of("test"), false),

        arguments(hasAnyOf("system", "ticket"), List.of("ticket"), true),
        arguments(hasAllOf("system", "ticket"), List.of("mytag", "ticket", "system", "develop"), true),
        arguments(hasAllOf("system", "ticket2"), List.of("mytag", "ticket", "system", "develop"), false),
        arguments(hasNoneOf("system", "ticket"), List.of("mytag"), true),
        arguments(hasNoneOf("system", "ticket"), List.of("mytag", "system"), false),

        arguments(hasTag("system").and(not(hasTag("ticket"))), List.of("mytag", "system"), true),
        arguments(hasTag("system").and(not(hasTag("ticket"))), List.of("ticket", "system"), false),
        arguments(hasTag("system").and(not(hasTag("ticket"))), List.of("ticket"), false),

        arguments(hasTag("system").or(not(hasTag("test-ticket"))), List.of("mytag", "system"), true),
        arguments(hasTag("system").or(not(hasTag("test-ticket"))), List.of("test-ticket"), false),
        arguments(hasTag("system").or(not(hasTag("test-ticket"))), List.of("mytag"), true)
    );
  }

  @ParameterizedTest(name = "{0} with tags {1} -> {2}")
  @MethodSource("tagSelectorCases")
  @DisplayName("The tag selector of a matcher selects the tag sets the matcher accepts")
  void tagSelector(MessageMatcher matcher, List<String> tagNames, boolean expected)
  {
    final var tagNamesWithDefault = Stream.concat(Stream.of(DEFAULT_TAG_NAME), tagNames.stream()).toList();

    assertEquals(expected, matcher.asTagSelector().match(tagNamesWithDefault));
  }
}
