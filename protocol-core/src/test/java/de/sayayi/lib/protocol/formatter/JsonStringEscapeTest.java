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
package de.sayayi.lib.protocol.formatter;

import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the escaping of string values by the JSON protocol formatter. The output must be US-ASCII compatible and
 * characters which are significant in HTML must be written as unicode escapes.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("JSON protocol formatter string escaping")
class JsonStringEscapeTest
{
  static Stream<Arguments> escapeCases()
  {
    return Stream.of(
        arguments("plain ascii", "abc XYZ 019 ~", "abc XYZ 019 ~"),
        arguments("quote", "a\"b", "a\\\"b"),
        arguments("backslash", "a\\b", "a\\\\b"),
        arguments("backspace", "\b", "\\b"),
        arguments("form feed", "\f", "\\f"),
        arguments("newline", "\n", "\\n"),
        arguments("carriage return", "\r", "\\r"),
        arguments("tab", "\t", "\\t"),
        arguments("html characters", "<a&b=c>", "\\u003ca\\u0026b\\u003dc\\u003e"),
        arguments("control characters", "\u0001\u001f", "\\u0001\\u001f"),
        arguments("delete is plain us-ascii", "\u007f", "\u007f"),
        arguments("latin-1 characters", "\u00e4\u00ff", "\\u00e4\\u00ff"),
        arguments("bmp characters", "\u20ac\u4e2d", "\\u20ac\\u4e2d"),
        arguments("highest char", "\uffff", "\\uffff"),
        arguments("surrogate pair", "\ud83d\ude00", "\\ud83d\\ude00")
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("escapeCases")
  @DisplayName("String values are escaped to US-ASCII compatible JSON")
  void escape(String description, String message, String expected)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.info().message(message);

    final var output = protocol.format(new JsonProtocolFormatter<>(false), any());

    assertTrue(output.contains("\"message\":\"" + expected + "\""), output);
    assertTrue(output.chars().allMatch(c -> c >= ' ' && c < 0x80), output);
  }
}
