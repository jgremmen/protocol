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
package de.sayayi.lib.protocol.message.formatter;

import de.sayayi.lib.protocol.Protocol.GenericMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static java.util.Locale.ROOT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


/**
 * Tests the formatters based on {@link java.text.MessageFormat} and {@link String#format(String, Object...)}.
 *
 * @author Jeroen Gremmen
 * @since 0.7.0
 */
@DisplayName("Indexed message formatters")
class IndexedMessageFormatterTest
{
  static Stream<Arguments> formatCases()
  {
    final var messageFormat = new JavaMessageFormatFormatter(ROOT);
    final var stringFormat = new JavaStringFormatFormatter(ROOT);

    // "dummy" is not an index and must be ignored
    final var piParameters = new HashMap<String,Object>();
    piParameters.put("0", 3.141592);
    piParameters.put("dummy", "lorem ipsum");
    piParameters.put("3", "pi");

    return Stream.of(
        arguments("MessageFormat", messageFormat, "this is a {0}", new Object[] { "message" }, "this is a message"),
        arguments("MessageFormat", messageFormat, "this is a {0}", Map.of("0", "test"), "this is a test"),
        arguments("MessageFormat", messageFormat, "{3} = {0,number,#.####}", piParameters, "pi = 3.1416"),

        arguments("String.format", stringFormat, "this is a %s", new Object[] { "message" }, "this is a message"),
        arguments("String.format", stringFormat, "this is a %s", Map.of("0", "test"), "this is a test"),
        arguments("String.format", stringFormat, "%4$s = %1$6.4f", piParameters, "pi = 3.1416")
    );
  }


  @ParameterizedTest(name = "{0}: \"{2}\" with {3} -> \"{4}\"")
  @MethodSource("formatCases")
  @SuppressWarnings("unchecked")
  @DisplayName("Messages are formatted from a parameter array or from named parameters with numeric names")
  void formatMessage(String name, AbstractIndexedMessageFormatter<String> formatter, String template,
                     Object parameters, String expected)
  {
    final var message = message(template);

    final var formatted = switch(parameters) {
      case Object[] parameterArray -> formatter.formatMessage(message, parameterArray);
      case Map<?,?> parameterMap -> {
        when(message.getParameterValues()).thenReturn((Map<String,Object>)parameterMap);
        yield formatter.formatMessage(message);
      }
      default -> throw new IllegalArgumentException("unsupported parameters: " + parameters);
    };

    assertEquals(expected, formatted);
  }


  @SuppressWarnings("unchecked")
  private static @NotNull GenericMessage<String> message(@NotNull String template)
  {
    final var message = (GenericMessage<String>)mock(GenericMessage.class);
    when(message.getMessage()).thenReturn(template);

    return message;
  }
}
