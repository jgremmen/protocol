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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasThrowable;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that resolving the class in a {@code throwable(...)} expression never initializes that class, so parsing an
 * expression cannot run arbitrary static initializers, and that errors raised while resolving the class are reported
 * as parser syntax errors.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Class resolution in throwable(...) expressions")
class ThrowableClassInitializationTest
{
  private static final String PREFIX = ThrowableClassInitializationTest.class.getName() + '$';

  static final AtomicBoolean SIDE_EFFECT_INITIALIZED = new AtomicBoolean();


  static Stream<Arguments> parsers()
  {
    return Stream.of(
        arguments("shared instance", MessageMatcherParser.INSTANCE),
        arguments("default class loader", new MessageMatcherParser(null, null)),
        arguments("explicit class loader",
            new MessageMatcherParser(ThrowableClassInitializationTest.class.getClassLoader(), null))
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("parsers")
  @DisplayName("A non-Throwable class is rejected without running its static initializer")
  void nonThrowableClassIsNotInitialized(String description, MessageMatcherParser parser)
  {
    final var ex = assertThrowsExactly(MessageMatcherParserException.class,
        () -> parser.parseMessageMatcher("throwable(" + PREFIX + "SideEffect)"));

    assertEquals("class not found or not of type Throwable", ex.getErrorMessage());
    assertFalse(SIDE_EFFECT_INITIALIZED.get(), "static initializer of SideEffect was executed");
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("parsers")
  @DisplayName("A non-Throwable class with a failing static initializer is reported as a syntax error")
  void failingInitializerIsSyntaxError(String description, MessageMatcherParser parser)
  {
    final var ex = assertThrowsExactly(MessageMatcherParserException.class,
        () -> parser.parseMessageMatcher("throwable(" + PREFIX + "FailingInitializer)"));

    assertEquals("class not found or not of type Throwable", ex.getErrorMessage());
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("parsers")
  @DisplayName("A Throwable class with a failing static initializer is resolved without initializing it")
  void throwableClassIsNotInitialized(String description, MessageMatcherParser parser)
  {
    assertEquals(hasThrowable(FailingInitializerException.class),
        parser.parseMessageMatcher("throwable(" + PREFIX + "FailingInitializerException)"));
  }




  static final class SideEffect
  {
    static {
      SIDE_EFFECT_INITIALIZED.set(true);
    }
  }


  static final class FailingInitializer
  {
    static {
      //noinspection ConstantValue
      if (true)
        throw new IllegalStateException("static initializer must not run");
    }
  }


  static final class FailingInitializerException extends RuntimeException
  {
    static {
      //noinspection ConstantValue
      if (true)
        throw new IllegalStateException("static initializer must not run");
    }
  }
}
