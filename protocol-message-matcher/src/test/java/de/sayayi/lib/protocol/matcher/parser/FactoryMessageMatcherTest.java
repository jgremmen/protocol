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

import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.between;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.testfixtures.CustomLevel.NOTICE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;


/**
 * Tests a {@link MessageMatcherParser} installed directly as the message matcher of a protocol factory.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Message matcher parser installed on a protocol factory")
class FactoryMessageMatcherTest
{
  @Test
  @DisplayName("The factory parses message matchers with the level resolver of the installed parser")
  void parseMessageMatcher()
  {
    final var factory = createFactory();

    assertEquals(
        is(NOTICE).toString(),
        factory.parseMessageMatcher("level(notice)").toString());
    assertEquals(
        between(NOTICE, ERROR).toString(),
        factory.parseMessageMatcher("between(notice, error)").toString());
  }


  @Test
  @DisplayName("The factory parses tag selectors with the installed parser")
  void parseTagSelector()
  {
    assertEquals(
        hasTag("ui").toString(),
        createFactory().parseTagSelector("ui").toString());
  }


  @Test
  @DisplayName("Syntax errors of the installed parser are passed on by the factory")
  void syntaxError()
  {
    final var factory = createFactory();
    final var ex = assertThrowsExactly(MessageMatcherParserException.class,
        () -> factory.parseMessageMatcher("level(trace)"));

    assertEquals("unknown level 'trace'", ex.getErrorMessage());
  }


  private static StringProtocolFactory createFactory()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    factory.setMessageMatcher(new MessageMatcherParser(null, name -> "notice".equals(name) ? NOTICE : null));

    return factory;
  }
}
