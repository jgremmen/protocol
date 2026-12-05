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
package de.sayayi.lib.protocol.formatter.internal;

import de.sayayi.lib.protocol.Level;

import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import static java.util.Locale.ROOT;


/**
 * Derives the names of levels, as used by the protocol formatters to represent a level in their output.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@Internal
public final class LevelNames
{
  /** Tells whether a class provides its own {@code toString()} implementation instead of inheriting it from Object. */
  private static final ClassValue<Boolean> HAS_OWN_TO_STRING = new ClassValue<>() {
    @Override
    protected Boolean computeValue(@NotNull Class<?> type)
    {
      try {
        return type.getMethod("toString").getDeclaringClass() != Object.class;
      } catch(NoSuchMethodException ex) {
        return false;
      }
    }
  };


  /** Utility class, not to be instantiated. */
  private LevelNames() {
  }


  /**
   * Returns the name of {@code level}: the lowercase {@link Object#toString() toString()} representation of the level
   * (e.g. {@code info} for {@link Level.Shared#INFO}), converted independently of the default locale. Levels which do
   * not provide their own {@code toString()} implementation, like levels created as lambda expressions, have no name.
   *
   * @param level  level, not {@code null}
   *
   * @return  lowercase level name, or {@code null} if the level has no name
   */
  @Contract(pure = true)
  public static String name(@NotNull Level level) {
    return HAS_OWN_TO_STRING.get(level.getClass()) ? level.toString().toLowerCase(ROOT) : null;
  }
}
