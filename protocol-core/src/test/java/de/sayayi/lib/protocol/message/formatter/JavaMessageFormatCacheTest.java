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
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static de.sayayi.lib.protocol.message.formatter.JavaMessageFormatFormatter.CACHE_SIZE;
import static java.util.Locale.ROOT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


/**
 * Tests the cache of parsed message patterns in {@link JavaMessageFormatFormatter}.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Java message format pattern cache")
class JavaMessageFormatCacheTest
{
  @Test
  @DisplayName("A pattern is parsed once and formats different parameters correctly")
  void patternReused()
  {
    final var formatter = new JavaMessageFormatFormatter(ROOT);
    final var message = message("{0} has {1,number,#.##} items");

    assertEquals("a has 1.5 items", formatter.formatMessage(message, new Object[] { "a", 1.5 }));
    assertEquals("b has 2 items", formatter.formatMessage(message, new Object[] { "b", 2 }));
    assertEquals("c has 3.33 items", formatter.formatMessage(message, new Object[] { "c", 3.333 }));
    assertEquals(1, formatter.getCacheSize());
  }


  @Test
  @DisplayName("The cache does not grow beyond its limit for many distinct patterns")
  void cacheBounded()
  {
    final var formatter = new JavaMessageFormatFormatter(ROOT);

    for(var n = 0; n < CACHE_SIZE * 4; n++)
      assertEquals("item " + n + ": x", formatter.formatMessage(message("item " + n + ": {0}"), new Object[] { "x" }));

    assertEquals(CACHE_SIZE, formatter.getCacheSize());
  }


  @Test
  @DisplayName("Concurrent formatting with a shared cached pattern produces correct results")
  void concurrentFormatting() throws Exception
  {
    final var formatter = new JavaMessageFormatFormatter(ROOT);
    final var message = message("{0} = {1,number,#.####}");
    final var tasks = new ArrayList<Callable<Boolean>>();

    for(var t = 0; t < 8; t++)
    {
      tasks.add(() -> {
        for(var n = 0; n < 2000; n++)
        {
          final var value = n / 7.0;
          final var expected = "v" + n + " = " + new java.text.DecimalFormat("#.####",
              java.text.DecimalFormatSymbols.getInstance(ROOT)).format(value);

          if (!expected.equals(formatter.formatMessage(message, new Object[] { "v" + n, value })))
            return false;
        }

        return true;
      });
    }

    try(var executor = Executors.newFixedThreadPool(8)) {
      for(Future<Boolean> result: executor.invokeAll(tasks))
        assertEquals(true, result.get());
    }
  }


  @Test
  @DisplayName("Concurrent formatting with many distinct patterns keeps the cache bounded and correct")
  void concurrentEviction() throws Exception
  {
    final var formatter = new JavaMessageFormatFormatter(ROOT);
    final var tasks = new ArrayList<Callable<Boolean>>();

    for(var t = 0; t < 8; t++)
    {
      final var thread = t;

      tasks.add(() -> {
        for(var n = 0; n < CACHE_SIZE * 4; n++)
        {
          // patterns overlap between threads, so the same pattern is inserted and evicted concurrently
          final var pattern = "item " + ((n + thread * 37) % (CACHE_SIZE * 2)) + ": {0}";
          final var expected = pattern.replace("{0}", "t" + thread);

          if (!expected.equals(formatter.formatMessage(message(pattern), new Object[] { "t" + thread })))
            return false;
        }

        return true;
      });
    }

    try(var executor = Executors.newFixedThreadPool(8)) {
      for(Future<Boolean> result: executor.invokeAll(tasks))
        assertEquals(true, result.get());
    }

    assertEquals(CACHE_SIZE, formatter.getCacheSize());
  }


  @SuppressWarnings("unchecked")
  private static GenericMessage<String> message(String pattern)
  {
    final var message = (GenericMessage<String>)mock(GenericMessage.class);
    when(message.getMessage()).thenReturn(pattern);

    return message;
  }
}
