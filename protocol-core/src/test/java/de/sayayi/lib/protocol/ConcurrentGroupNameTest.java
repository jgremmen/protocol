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

import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static java.time.Duration.ofSeconds;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Tests group names when separate protocol groups of the same parent are used by different threads, as documented for
 * {@link ProtocolGroup}: naming groups in one thread must neither fail because of entries added by other threads nor
 * allow the same name to be registered twice.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Group names with one group per thread")
class ConcurrentGroupNameTest
{
  private static final int THREADS = 8;
  private static final int ROUNDS = 20;
  private static final int GROUPS_PER_THREAD = 200;


  @Test
  @DisplayName("Named groups can be created while other threads add entries to their groups")
  void namedGroupsInParallel()
  {
    assertTimeoutPreemptively(ofSeconds(60), () -> {
      for(var round = 0; round < ROUNDS; round++)
      {
        final var root = StringProtocolFactory.createPlainTextFactory().createProtocol();
        final var groups = new ArrayList<ProtocolGroup<String>>();

        for(var t = 0; t < THREADS; t++)
          groups.add(root.createGroup());

        runInParallel(t -> {
          final var group = groups.get(t);

          for(var n = 0; n < GROUPS_PER_THREAD; n++)
          {
            group.add(INFO).message("message " + n);
            group.createGroup("t" + t + "-g" + n).add(INFO).message("nested");
          }

          return null;
        });

        for(var t = 0; t < THREADS; t++)
          for(var n = 0; n < GROUPS_PER_THREAD; n++)
            assertTrue(root.getGroupByName("t" + t + "-g" + n).isPresent());
      }
    });
  }


  @Test
  @DisplayName("A name claimed concurrently by several threads is registered exactly once")
  void sameNameInParallel()
  {
    assertTimeoutPreemptively(ofSeconds(60), () -> {
      for(var round = 0; round < ROUNDS; round++)
      {
        final var root = StringProtocolFactory.createPlainTextFactory().createProtocol();
        final var groups = new ArrayList<ProtocolGroup<String>>();

        for(var t = 0; t < THREADS; t++)
          groups.add(root.createGroup());

        final var created = new AtomicInteger();

        runInParallel(t -> {
          try {
            groups.get(t).createGroup("shared");
            created.incrementAndGet();
          } catch(ProtocolException ignored) {
          }

          return null;
        });

        assertEquals(1, created.get());
      }
    });
  }


  private static void runInParallel(ThreadTask task) throws Exception
  {
    final ExecutorService executor = Executors.newFixedThreadPool(THREADS);
    final var start = new CountDownLatch(1);

    try {
      final var futures = new ArrayList<Future<Void>>();

      for(var t = 0; t < THREADS; t++)
      {
        final var threadIndex = t;
        futures.add(executor.submit((Callable<Void>)() -> {
          start.await();
          return task.run(threadIndex);
        }));
      }

      start.countDown();

      for(var future: futures)
        future.get();
    } finally {
      executor.shutdownNow();
    }
  }




  /**
   * Work performed by one thread, identified by its index.
   */
  @FunctionalInterface
  private interface ThreadTask
  {
    /**
     * Performs the work of one thread.
     *
     * @param threadIndex  index of the thread, starting at 0
     *
     * @return  always {@code null}
     *
     * @throws Exception  if the work fails
     */
    Void run(int threadIndex) throws Exception;
  }
}
