/*
 * Copyright 2021 Jeroen Gremmen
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

import java.util.stream.Stream;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasThrowable;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the throwable matcher, which accepts messages with a throwable of the requested type.
 *
 * @author Jeroen Gremmen
 * @since 1.0.0
 */
@DisplayName("Throwable matchers")
class HasThrowableMatcherTest
{
  static Stream<Arguments> matchers()
  {
    final var npe = new NullPointerException();

    return Stream.of(
        arguments("throwable", npe, hasThrowable(), true),
        arguments("throwable", null, hasThrowable(), false),
        arguments("throwable(RuntimeException)", npe, hasThrowable(RuntimeException.class), true),
        arguments("throwable(NullPointerException)", npe, hasThrowable(NullPointerException.class), true),
        arguments("throwable(IllegalStateException)", npe, hasThrowable(IllegalStateException.class), false),
        arguments("throwable(RuntimeException)", null, hasThrowable(RuntimeException.class), false)
    );
  }

  @ParameterizedTest(name = "{0} with throwable {1} -> {3}")
  @MethodSource("matchers")
  @DisplayName("The matcher accepts messages with a throwable of the requested type")
  void matches(String description, Throwable throwable, MessageMatcher matcher, boolean expected)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();

    if (throwable == null)
      protocol.error().message("message");
    else
      protocol.error(throwable).message("message");

    assertEquals(expected, protocol.matches(matcher));
  }
}
