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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that spaces, tabs, line feeds and carriage returns are accepted as whitespace in message matcher and tag
 * selector expressions.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Whitespace in expressions")
class WhitespaceTest extends AbstractMatcherParserTest
{
  private static final MessageMatcherParser PARSER = MessageMatcherParser.INSTANCE;


  static Stream<Arguments> whitespaceVariants()
  {
    return Stream.of(
        arguments("spaces", " "),
        arguments("multiple spaces", "   "),
        arguments("tab", "\t"),
        arguments("line feed", "\n"),
        arguments("carriage return and line feed", "\r\n"),
        arguments("carriage return", "\r"),
        arguments("line feed and indentation", "\n    "),
        arguments("mixed whitespace", " \t\r\n\t ")
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("whitespaceVariants")
  @DisplayName("Message matcher expressions accept the whitespace between, before and after tokens")
  void messageMatcherWhitespace(String description, String whitespace)
  {
    final var expression = String.join(whitespace,
        "", "info", "and", "any-of(", "ui", ",", "support", ")", "");

    assertEquals(PARSER.parseMessageMatcher("info and any-of(ui, support)").toString(),
        PARSER.parseMessageMatcher(expression).toString());
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("whitespaceVariants")
  @DisplayName("Tag selector expressions accept the whitespace between, before and after tokens")
  void tagSelectorWhitespace(String description, String whitespace)
  {
    final var selector = PARSER.parseTagSelector(String.join(whitespace,
        "", "ui", "and", "not(", "debug-tag", ")", ""));

    assertTrue(selector.match(asTagNameSet("ui")));
    assertFalse(selector.match(asTagNameSet("ui", "debug-tag")));
  }


  @Test
  @DisplayName("A syntax error in a multi-line expression is reported with its line")
  void syntaxErrorInMultiLineExpression()
  {
    final var ex = assertThrowsExactly(MessageMatcherParserException.class,
        () -> PARSER.parseMessageMatcher("info and\n  tag("));

    assertEquals("expecting tag name", ex.getErrorMessage());
    assertTrue(ex.getSyntaxError().contains("tag("), ex.getSyntaxError());
  }
}
