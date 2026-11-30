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
package de.sayayi.lib.protocol.matcher.parser;

import de.sayayi.lib.protocol.matcher.MessageMatchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.regex.PatternSyntaxException;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that an invalid regular expression in {@code in-group-regex(...)} is reported as a parser syntax error
 * instead of a raw {@link PatternSyntaxException}.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Invalid regular expressions in expressions")
class InvalidRegexTest
{
  private static final MessageMatcherParser PARSER = MessageMatcherParser.INSTANCE;


  static Stream<Arguments> invalidRegexExpressions()
  {
    return Stream.of(
        arguments("unclosed character class", "in-group-regex('[')", "["),
        arguments("unclosed group", "in-group-regex('(a')", "(a"),
        arguments("dangling quantifier", "in-group-regex('*')", "*"),
        arguments("illegal repetition range", "in-group-regex('a{2,1}')", "a{2,1}"),
        arguments("double quoted regex", "in-group-regex(\"[\")", "["),
        arguments("regex inside a compound expression", "info and (tag(ui) or in-group-regex('['))", "["),
        arguments("regex on a following line", "info and\n  in-group-regex('[')", "[")
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidRegexExpressions")
  @DisplayName("An invalid regex is reported as a syntax error with its cause")
  void invalidRegex(String description, String expression, String regex)
  {
    final var ex = assertThrowsExactly(MessageMatcherParserException.class,
        () -> PARSER.parseMessageMatcher(expression));
    final var cause = assertInstanceOf(PatternSyntaxException.class, ex.getCause());

    assertEquals("invalid regular expression: " + cause.getDescription(), ex.getErrorMessage());
    assertEquals(regex, cause.getPattern());
    assertTrue(ex.getSyntaxError().contains(regex), ex.getSyntaxError());
  }


  static Stream<Arguments> validRegexExpressions()
  {
    return Stream.of(
        arguments("in-group-regex('g.*')", "g.*"),
        arguments("in-group-regex('[a-z]+-[0-9]')", "[a-z]+-[0-9]"),
        arguments("in-group-regex('')", "")
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("validRegexExpressions")
  @DisplayName("A valid regex is accepted")
  void validRegex(String expression, String regex)
  {
    assertEquals(MessageMatchers.inGroupRegex(regex).toString(),
        PARSER.parseMessageMatcher(expression).toString());
  }
}
