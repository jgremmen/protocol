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

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that message matcher expressions are parsed into the expected matchers. The parsed matcher is compared with a
 * matcher built using {@link de.sayayi.lib.protocol.matcher.MessageMatchers MessageMatchers}; how matchers match
 * messages is tested in the core module.
 *
 * @author Jeroen Gremmen
 * @since 1.2.0
 */
@DisplayName("Message matcher")
@TestMethodOrder(MethodOrderer.DisplayName.class)
class MessageMatcherParserTest
{
  private static final MessageMatcherParser PARSER = MessageMatcherParser.INSTANCE;
  private static final Level TRACE = () -> 50;


  static Stream<Arguments> matcherCases()
  {
    return Stream.of(
        arguments("any", any()),
        arguments("none", none()),

        arguments("tag('default')", any()),
        arguments("tag(system)", hasTag("system")),
        arguments("tag('')", none()),

        arguments("any-of('default', default)", any()),
        arguments("any-of ( system, ticket ) ", hasAnyOf("system", "ticket")),
        arguments("any-of('','')", none()),

        arguments("all-of('default', default)", any()),
        arguments("all-of ( system, ticket ) ", hasAllOf("system", "ticket")),
        arguments("all-of('','')", none()),

        arguments("none-of('default', default)", none()),
        arguments("none-of ( system, ticket ) ", hasNoneOf("system", "ticket")),
        arguments("none-of('','')", any()),

        arguments("in-root", inRoot()),
        arguments("in-group", inGroup()),
        arguments("in-group('mygroup')", inGroup("mygroup")),
        arguments("in-group-regex('my\\x2e*')", inGroupRegex("my.*")),

        arguments("message('MSG-001')", hasMessage("MSG-001")),
        arguments("message('')", none()),

        arguments("level(info)", is(INFO)),
        arguments("level(WARN)", is(WARN)),
        arguments("error", isError()),

        arguments("throwable", hasThrowable()),
        arguments("throwable(java.lang.Exception)", hasThrowable(Exception.class)),

        arguments("has-param('msg')", hasParam("msg")),
        arguments("has-param('')", none()),
        arguments("has-param-value('msg')", hasParamValue("msg")),
        arguments("has-param-value('')", none()),

        arguments("throwable and error and message('ID')", hasThrowable().and(isError()).and(hasMessage("ID"))),
        arguments("and(throwable, message('ID'))", hasThrowable().and(hasMessage("ID"))),
        arguments("throwable or error or message('ID')", hasThrowable().or(isError()).or(hasMessage("ID"))),
        arguments("or(error, message('ID'))", isError().or(hasMessage("ID"))),
        arguments("not(throwable)", not(hasThrowable())),
        arguments("(info)", isInfo())
    );
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("matcherCases")
  @DisplayName("An expression is parsed into the equivalent programmatic matcher")
  void parse(String expression, MessageMatcher expected) {
    assertEquals(expected, PARSER.parseMessageMatcher(expression));
  }


  static Stream<Arguments> customLevelCases()
  {
    return Stream.of(
        arguments("level(TrAcE)", TRACE),
        arguments("level(trace)", TRACE),
        arguments("level(info)", INFO));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("customLevelCases")
  @DisplayName("Level names are resolved case-insensitively by the level resolver, then as shared levels")
  void customLevel(String expression, Level expectedLevel)
  {
    final var parser = new MessageMatcherParser(null, l -> "trace".equalsIgnoreCase(l) ? TRACE : null);

    assertEquals(is(expectedLevel), parser.parseMessageMatcher(expression));
  }


  static Stream<Arguments> invalidExpressions()
  {
    return Stream.of(
        arguments("", "expecting message matcher"),
        arguments("all-of%(", "message matcher syntax error at '%'"),
        arguments("all-of(", "expecting tag name"),
        arguments("all-of(all-of)", "expecting tag name"),
        arguments("level(tracer)", "unknown level 'tracer'"),
        arguments("throwable(java.lang.String)", "class not found or not of type Throwable"),
        arguments("throwable(aa.bb.cc.dd.ee.Class)", "class not found or not of type Throwable"));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("invalidExpressions")
  @DisplayName("An invalid expression is rejected with a descriptive error message")
  void invalidExpression(String expression, String expectedErrorMessage)
  {
    final var ex = assertThrowsExactly(MessageMatcherParserException.class,
        () -> PARSER.parseMessageMatcher(expression));

    assertEquals(expectedErrorMessage, ex.getErrorMessage());
  }
}
