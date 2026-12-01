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
package de.sayayi.lib.protocol.modulepath;

import de.sayayi.lib.protocol.exception.MessageMatcherException;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Tests the protocol core module on the module path, without the message matcher module.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Protocol core on the module path")
class CoreModuleTest
{
  @Test
  @DisplayName("The protocol core is loaded as named module")
  void namedModule()
  {
    final var module = StringProtocolFactory.class.getModule();

    assertTrue(module.isNamed());
    assertEquals("de.sayayi.lib.protocol", module.getName());
  }


  @Test
  @DisplayName("Protocols can be created and queried with message matchers")
  void createProtocol()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.error().message("message");

    assertTrue(protocol.matches(isError()));
  }


  @Test
  @DisplayName("Without a message matcher service provider, matcher expressions are not supported")
  void noMessageMatcherProvider()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();

    assertEquals("parseMessageMatcher not supported",
        assertThrowsExactly(
            MessageMatcherException.class,
            () -> factory.parseMessageMatcher("error"))
            .getMessage());
  }
}
