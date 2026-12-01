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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static java.time.Duration.ofSeconds;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;


/**
 * Tests that the shared parser instance reports syntax errors reliably when valid and invalid expressions are parsed
 * concurrently, so error recovery state of one parse cannot suppress the error of another parse.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Concurrent parsing")
class ConcurrentParseTest
{
  private static final List<String> VALID = List.of(
      "error", "warn and tag(audit)", "not(throwable(java.io.IOException))", "any-of(a, b) or info");

  private static final List<String> INVALID = List.of(
      "throwable(", "error and", "and", "tag(", "info or or warn", ")");


  @Test
  @DisplayName("Every invalid expression throws and every valid expression parses")
  void mixedExpressions()
  {
    assertTimeoutPreemptively(ofSeconds(60), () -> {
      final var parser = MessageMatcherParser.INSTANCE;
      final var start = new CountDownLatch(1);
      final var tasks = new ArrayList<Callable<Integer>>();

      for(var t = 0; t < 8; t++)
      {
        final var thread = t;

        tasks.add(() -> {
          start.await();

          var failures = 0;

          for(var n = 0; n < 2000; n++)
          {
            if ((n + thread) % 2 == 0)
            {
              try {
                //noinspection ResultOfMethodCallIgnored
                parser.parseMessageMatcher(VALID.get(n % VALID.size()));
              } catch(MessageMatcherParserException ex) {
                failures++;
              }
            }
            else
            {
              try {
                //noinspection ResultOfMethodCallIgnored
                parser.parseMessageMatcher(INVALID.get(n % INVALID.size()));
                failures++;
              } catch(MessageMatcherParserException ignored) {
              }
            }
          }

          return failures;
        });
      }

      try(var executor = Executors.newFixedThreadPool(8)) {
        final var results = new ArrayList<Future<Integer>>();

        for(var task: tasks)
          results.add(executor.submit(task));

        start.countDown();

        for(var result: results)
          assertEquals(0, result.get());
      }
    });
  }
}
