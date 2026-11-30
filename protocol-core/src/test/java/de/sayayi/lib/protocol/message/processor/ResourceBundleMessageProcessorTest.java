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
package de.sayayi.lib.protocol.message.processor;

import de.sayayi.lib.protocol.exception.ProtocolException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.Enumeration;
import java.util.ListResourceBundle;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.stream.Stream;

import static java.util.Collections.emptyEnumeration;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests resolving messages from a resource bundle and the exceptions reported for unusable keys.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Resource bundle message processor")
class ResourceBundleMessageProcessorTest
{
  private static final ResourceBundle BUNDLE = new ListResourceBundle() {
    @Override
    protected Object[][] getContents()
    {
      return new Object[][] {
          { "greeting", "Hello" },
          { "number", 42 }
      };
    }
  };

  private static final ResourceBundleMessageProcessor PROCESSOR = new ResourceBundleMessageProcessor(BUNDLE);


  @Test
  @DisplayName("A message is resolved by its key")
  void messageByKey()
  {
    final var message = PROCESSOR.processMessage("greeting");

    assertEquals("greeting", message.id());
    assertEquals("Hello", message.message());
  }


  static Stream<Arguments> unusableKeys()
  {
    return Stream.of(
        arguments("missing key", "missing", MissingResourceException.class),
        arguments("value which is not a string", "number", ClassCastException.class)
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("unusableKeys")
  @DisplayName("An unusable key is reported as protocol exception with the bundle's exception as cause")
  void unusableKey(String description, String key, Class<? extends RuntimeException> causeType)
  {
    final var ex = assertThrowsExactly(ProtocolException.class, () -> PROCESSOR.processMessage(key));

    assertEquals("cannot process resource with key '" + key + "'", ex.getMessage());
    assertInstanceOf(causeType, ex.getCause());
  }


  @Test
  @DisplayName("Other exceptions thrown by the bundle are not wrapped")
  void otherExceptionsAreNotWrapped()
  {
    final var failure = new IllegalStateException("bundle broken");
    final var processor = new ResourceBundleMessageProcessor(new ResourceBundle() {
      @Override
      protected Object handleGetObject(@NotNull String key) {
        throw failure;
      }

      @Override
      public @NotNull Enumeration<String> getKeys() {
        return emptyEnumeration();
      }
    });

    assertSame(failure, assertThrowsExactly(IllegalStateException.class, () -> processor.processMessage("key")));
  }
}
