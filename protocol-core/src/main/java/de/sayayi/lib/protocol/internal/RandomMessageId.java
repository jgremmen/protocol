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
package de.sayayi.lib.protocol.internal;

import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;


/**
 * Generates random message identifiers.
 * <p>
 * Identifiers are random (version 4) UUIDs built from {@link ThreadLocalRandom}. Unlike {@link UUID#randomUUID()},
 * which draws from a shared {@link java.security.SecureRandom}, generating an identifier never blocks other threads.
 * Message identifiers only need to be unique, so they are not cryptographically unpredictable and must not be used as
 * secrets.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@Internal
public final class RandomMessageId
{
  /** Prevents instantiation of this utility class. */
  private RandomMessageId() {
  }


  /**
   * Returns a new random message identifier in the string representation of a version 4 UUID.
   *
   * @return  new random message identifier, never {@code null}
   */
  @Contract(value = "-> new", pure = true)
  public static @NotNull String next()
  {
    final var random = ThreadLocalRandom.current();

    // set version 4 in the most significant bits and the IETF variant in the least significant bits
    return new UUID(
        (random.nextLong() & ~0xf000L) | 0x4000L,
        (random.nextLong() & 0x3fffffffffffffffL) | 0x8000000000000000L)
        .toString();
  }
}
