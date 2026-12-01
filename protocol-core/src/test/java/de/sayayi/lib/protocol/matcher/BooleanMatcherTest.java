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
import org.junit.jupiter.api.Test;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.none;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Tests the boolean matchers {@code any()} and {@code none()}.
 *
 * @author Jeroen Gremmen
 * @since 1.0.0
 */
@DisplayName("Boolean matchers")
class BooleanMatcherTest
{
  @Test
  @DisplayName("any() matches every message and none() matches no message")
  void anyAndNone()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.debug().message("message");

    assertTrue(protocol.matches(any()));
    assertFalse(protocol.matches(none()));
  }
}
