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
package de.sayayi.lib.protocol;

import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests retrieving protocol parameter values with {@link Protocol#get(String, Class)}.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Protocol parameters")
class ProtocolParameterTest
{
  static Stream<Arguments> typedGetCases()
  {
    return Stream.of(
        // value, requested type, expected result
        arguments(5, int.class, 5),
        arguments(5, Integer.class, 5),
        arguments(5, Number.class, 5),
        arguments(5, Object.class, 5),
        arguments(5, long.class, null),
        arguments(5, Long.class, null),
        arguments(5, String.class, null),
        arguments(5L, long.class, 5L),
        arguments(true, boolean.class, true),
        arguments(1.5, double.class, 1.5),
        arguments(1.5f, float.class, 1.5f),
        arguments('c', char.class, 'c'),
        arguments((byte)7, byte.class, (byte)7),
        arguments((short)7, short.class, (short)7),
        arguments("text", String.class, "text"),
        arguments("text", CharSequence.class, "text"),
        arguments("text", int.class, null)
    );
  }

  @ParameterizedTest(name = "value {0} as {1} -> {2}")
  @MethodSource("typedGetCases")
  @DisplayName("get(name, type) returns the value if it matches the type, primitive types match their wrapper type")
  void typedGet(Object value, Class<?> type, Object expected)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol().set("p", value);

    assertEquals(expected, protocol.get("p", type));
  }


  @Test
  @DisplayName("get(name, type) returns null for a missing parameter and for a null value")
  void typedGetMissingOrNull()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol().set("null", null);

    assertNull(protocol.get("missing", int.class));
    assertNull(protocol.get("null", Object.class));
    assertNull(protocol.get("null", int.class));
  }


  static Stream<Class<?>> voidTypes() {
    return Stream.of(void.class, Void.class);
  }

  @ParameterizedTest(name = "get(name, {0})")
  @MethodSource("voidTypes")
  @DisplayName("get(name, type) rejects void.class and Void.class with an IllegalArgumentException")
  void typedGetRejectsVoid(Class<?> voidType)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol().set("p", 5);

    final var ex = assertThrows(IllegalArgumentException.class, () -> protocol.get("p", voidType));
    assertEquals("type must not be void", ex.getMessage());
  }


  @Test
  @DisplayName("Groups and message parameter builders return parameters inherited from the root protocol")
  void typedGetInherited()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol().set("count", 5);
    final var group = protocol.createGroup();

    assertEquals(5, group.get("count", int.class));
    assertEquals(5, group.info().message("m").get("count", int.class));
    assertEquals(5, protocol.info().message("m").get("count", int.class));
  }
}
