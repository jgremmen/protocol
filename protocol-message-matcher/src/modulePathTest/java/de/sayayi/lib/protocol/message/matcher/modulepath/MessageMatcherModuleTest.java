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
package de.sayayi.lib.protocol.message.matcher.modulepath;

import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Tests the message matcher module on the module path.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Message matcher on the module path")
class MessageMatcherModuleTest
{
  @Test
  @DisplayName("The protocol factory finds the message matcher parser as service provider")
  void parserIsServiceProvider() {
    assertEquals(isError(), StringProtocolFactory.createPlainTextFactory().parseMessageMatcher("error"));
  }


  @Test
  @DisplayName("Protocols can be queried with matcher expressions")
  void matchExpression()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.warn().message("message");

    assertTrue(protocol.matches("warn"));
    assertFalse(protocol.matches("error"));
  }
}
