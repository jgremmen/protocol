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
package de.sayayi.lib.protocol.matcher;

import de.sayayi.lib.protocol.Level;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.between;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the validation of the level range passed to {@link MessageMatchers#between(Level, Level)}.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Between level bounds")
class BetweenBoundsTest
{
  private static final Level SEVERITY_250 = () -> 250;


  static Stream<Arguments> validRanges()
  {
    return Stream.of(
        arguments(INFO, INFO),
        arguments(DEBUG, ERROR),
        arguments(INFO, WARN),
        arguments(LOWEST, HIGHEST),
        arguments(WARN, HIGHEST),
        arguments(INFO, SEVERITY_250),
        arguments(SEVERITY_250, WARN)
    );
  }


  @ParameterizedTest(name = "between({0}, {1})")
  @MethodSource("validRanges")
  @DisplayName("A range with the lower level not more severe than the upper level is accepted")
  void validRange(Level levelLow, Level levelHigh) {
    assertDoesNotThrow(() -> between(levelLow, levelHigh));
  }


  static Stream<Arguments> reversedRanges()
  {
    return Stream.of(
        arguments(ERROR, DEBUG),
        arguments(WARN, INFO),
        arguments(HIGHEST, LOWEST),
        arguments(HIGHEST, ERROR),
        arguments(SEVERITY_250, INFO),
        arguments(WARN, SEVERITY_250)
    );
  }


  @ParameterizedTest(name = "between({0}, {1})")
  @MethodSource("reversedRanges")
  @DisplayName("A reversed range is rejected")
  void reversedRange(Level levelLow, Level levelHigh)
  {
    final var ex = assertThrowsExactly(
        IllegalArgumentException.class,
        () -> between(levelLow, levelHigh));

    assertEquals("levelLow (" + levelLow + ") must not be more severe than levelHigh (" + levelHigh + ')',
        ex.getMessage());
  }
}
