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

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * @author Jeroen Gremmen
 */
@DisplayName("Level matchers")
class LevelMatcherTest
{
  private static final List<Level> LEVELS = List.of(LOWEST, DEBUG, INFO, WARN, ERROR, HIGHEST);


  static Stream<Arguments> levels()
  {
    return LEVELS.stream().flatMap(messageLevel -> LEVELS.stream().map(matcherLevel ->
        arguments(messageLevel, matcherLevel, messageLevel.severity() >= matcherLevel.severity())));
  }

  @ParameterizedTest(name = "message level {0}, is({1}) -> {2}")
  @MethodSource("levels")
  @DisplayName("is(level) matches messages with the same or a more severe level")
  void levelMatches(Level messageLevel, Level matcherLevel, boolean expected)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.add(messageLevel).message("message");

    assertEquals(expected, protocol.matches(is(matcherLevel)));
  }


  @Test
  @DisplayName("The message level is capped by the level limit of its group")
  void levelCappedByLevelLimit()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final var group = protocol.createGroup().setLevelLimit(INFO);
    group.error().message("message");

    assertTrue(protocol.matches(is(INFO)));
    assertFalse(protocol.matches(isWarn()));
  }
}
