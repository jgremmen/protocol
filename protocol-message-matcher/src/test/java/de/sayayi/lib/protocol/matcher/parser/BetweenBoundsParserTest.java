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

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.between;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the validation of the level range in {@code between(...)} expressions.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Between level bounds in expressions")
class BetweenBoundsParserTest
{
  private static final Level NOTICE = () -> 250;
  private static final MessageMatcherParser PARSER =
      new MessageMatcherParser(null, name -> "notice".equals(name) ? NOTICE : null);


  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {
      "between(info, info)", "between(debug, error)", "between(info, notice)", "between(notice, 'warn')",
      "between('debug', \"error\")"
  })
  @DisplayName("A range with the first level not more severe than the second level is accepted")
  void validRange(String expression) {
    assertDoesNotThrow(() -> PARSER.parseMessageMatcher(expression));
  }


  static Stream<Arguments> parsedRanges()
  {
    return Stream.of(
        arguments("between(info, info)", between(INFO, INFO)),
        arguments("between(debug, error)", between(DEBUG, ERROR)),
        arguments("between(info, notice)", between(INFO, NOTICE)),
        arguments("between(notice, 'warn')", between(NOTICE, WARN)),
        arguments("between('debug', \"error\")", between(DEBUG, ERROR)),
        arguments("between(warn, error) and tag(ui)", between(WARN, ERROR).and(hasTag("ui")))
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("parsedRanges")
  @DisplayName("A range expression is parsed into the same matcher as MessageMatchers.between()")
  void parsedRange(String expression, MessageMatcher expected) {
    assertEquals(expected, PARSER.parseMessageMatcher(expression));
  }


  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {
      "between(error, debug)", "between(warn, info)", "between(notice, info)", "between('warn', notice)",
      "info and between(error, warn)"
  })
  @DisplayName("A reversed range is reported as a syntax error")
  void reversedRange(String expression)
  {
    final var ex = assertThrowsExactly(MessageMatcherParserException.class,
        () -> PARSER.parseMessageMatcher(expression));

    assertEquals("lowest level must not be more severe than highest level", ex.getErrorMessage());
    assertTrue(ex.getSyntaxError().contains("between("), ex.getSyntaxError());
  }
}
