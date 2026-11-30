/*
 * Copyright 2022 Jeroen Gremmen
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
package de.sayayi.lib.protocol.matcher.parser;

import de.sayayi.lib.protocol.matcher.MessageMatcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasAllOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasAnyOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasNoneOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.none;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that tag selector expressions are parsed into the expected tag selectors. The parsed selector is compared with
 * the tag selector of a matcher built using {@link de.sayayi.lib.protocol.matcher.MessageMatchers MessageMatchers}; how
 * tag selectors match tags is tested in the core module.
 *
 * @author Jeroen Gremmen
 * @since 1.2.0
 */
@DisplayName("Tag selector")
class TagSelectorParserTest
{
  private static final MessageMatcherParser PARSER = MessageMatcherParser.INSTANCE;


  static Stream<Arguments> tagSelectorCases()
  {
    return Stream.of(
        arguments("any", any()),
        arguments("none", none()),

        arguments("default", any()),
        arguments("tag(system)", hasTag("system")),
        arguments("tag('')", none()),

        arguments("any-of('default', default)", any()),
        arguments("any-of ( system, ticket ) ", hasAnyOf("system", "ticket")),
        arguments("any-of('','')", none()),

        arguments("all-of('default', default)", any()),
        arguments("all-of ( system, ticket ) ", hasAllOf("system", "ticket")),
        arguments("all-of('','')", none()),

        arguments("none-of('default', default)", none()),
        arguments("none-of ( 'syst\\u0065m', ticket ) ", hasNoneOf("system", "ticket")),
        arguments("none-of('','')", any()),

        arguments("system and not(ticket)", hasTag("system").and(not(hasTag("ticket")))),
        arguments("system or not(test-ticket)", hasTag("system").or(not(hasTag("test-ticket"))))
    );
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("tagSelectorCases")
  @DisplayName("An expression is parsed into the tag selector of the equivalent programmatic matcher")
  void parse(String expression, MessageMatcher expected) {
    assertEquals(expected.asTagSelector(), PARSER.parseTagSelector(expression));
  }
}
