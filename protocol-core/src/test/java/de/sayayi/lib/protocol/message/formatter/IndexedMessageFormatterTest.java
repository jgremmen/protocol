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
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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


  static Stream<Arguments> parameterNames()
  {
    return Stream.of(
        arguments("0", 0),
        arguments("5", 5),
        arguments("31", 31),
        arguments("05", 5),
        arguments("007", 7),
        arguments("32", null),
        arguments("100", null),
        arguments("99999999999", null),
        arguments("", null),
        arguments("-1", null),
        arguments("-0", null),
        arguments("+5", null),
        arguments(" 5", null),
        arguments("5a", null),
        arguments("a5", null),
        arguments("\u0665", null),  // ARABIC-INDIC DIGIT FIVE
        arguments("dummy", null));
  }


  @ParameterizedTest(name = "{0} -> index {1}")
  @MethodSource("parameterNames")
  @DisplayName("A parameter name is used as index only if it consists of ASCII digits and does not exceed 31")
  void parameterNameToIndex(String parameterName, Integer expectedIndex)
  {
    final var parameters = collectParameters(Map.of(parameterName, "value"));
    final var expected = new Object[parameters.length];

    if (expectedIndex != null)
      expected[expectedIndex] = "value";

    assertArrayEquals(expected, parameters);
  }


  static Stream<Arguments> parameterArrayLengths()
  {
    return Stream.of(
        arguments("0", 4),
        arguments("3", 4),
        arguments("4", 8),
        arguments("7", 8),
        arguments("8", 16),
        arguments("15", 16),
        arguments("16", 32),
        arguments("31", 32));
  }


  @ParameterizedTest(name = "largest index {0} -> {1} elements")
  @MethodSource("parameterArrayLengths")
  @DisplayName("The parameter array has at least 4 elements and grows to the next power of two above the largest index")
  void parameterArrayLength(String parameterName, int expectedLength) {
    assertEquals(expectedLength, collectParameters(Map.of(parameterName, "value")).length);
  }


  /**
   * Returns the parameter array the formatter passes to {@code formatMessage(GenericMessage, Object[])} for the given
   * named parameters.
   */
  @SuppressWarnings("unchecked")
  private static Object @NotNull [] collectParameters(@NotNull Map<String,Object> parameterValues)
  {
    final var formatter = new ParameterCollectingFormatter();
    final var message = message("");

    when(message.getParameterValues()).thenReturn(parameterValues);
    formatter.formatMessage(message);

    return formatter.parameters;
  }


  @SuppressWarnings("unchecked")
  private static @NotNull GenericMessage<String> message(@NotNull String template)
  {
    final var message = (GenericMessage<String>)mock(GenericMessage.class);
    when(message.getMessage()).thenReturn(template);

    return message;
  }




  /** Formatter keeping the parameter array it receives. */
  private static final class ParameterCollectingFormatter extends AbstractIndexedMessageFormatter<String>
  {
    private Object[] parameters;


    @Override
    protected @NotNull String formatMessage(@NotNull GenericMessage<String> message, @NotNull Object[] parameters)
    {
      this.parameters = parameters;
      return "";
    }
  }
}
