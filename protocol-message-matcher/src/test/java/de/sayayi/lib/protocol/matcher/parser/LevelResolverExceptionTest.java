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

import de.sayayi.lib.protocol.Level;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.function.Function;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;


/**
 * Tests how exceptions thrown by a level resolver are handled by the parser.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Level resolver exceptions")
class LevelResolverExceptionTest
{
  private static final Level NOTICE = () -> 250;
  private static final IllegalArgumentException UNKNOWN = new IllegalArgumentException("no such level");

  /** Resolver which throws for every name except {@code notice}, like an enum's {@code valueOf}. */
  private static final Function<String,Level> THROWING_RESOLVER = name -> {
    if ("notice".equals(name))
      return NOTICE;

    throw UNKNOWN;
  };


  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = { "level(trace)", "level('trace')", "between(trace, error)", "between(info, 'trace')" })
  @DisplayName("The exception of the resolver is the cause of the unknown level syntax error")
  void resolverExceptionIsCause(String expression)
  {
    final var parser = new MessageMatcherParser(null, THROWING_RESOLVER);
    final var ex = assertThrowsExactly(MessageMatcherParserException.class,
        () -> parser.parseMessageMatcher(expression));

    assertEquals("unknown level 'trace'", ex.getErrorMessage());
    assertSame(UNKNOWN, ex.getCause());
  }


  @Test
  @DisplayName("A name rejected by the resolver is still checked against the shared levels")
  void sharedLevelAfterResolverException()
  {
    final var parser = new MessageMatcherParser(null, THROWING_RESOLVER);

    assertEquals(is(Level.Shared.WARN).toString(), parser.parseMessageMatcher("level('WARN')").toString());
  }


  @Test
  @DisplayName("A name resolved by the resolver is used")
  void resolvedLevel()
  {
    final var parser = new MessageMatcherParser(null, THROWING_RESOLVER);

    assertEquals(is(NOTICE).toString(), parser.parseMessageMatcher("level(notice)").toString());
  }


  @Test
  @DisplayName("A resolver returning null reports the unknown level without a cause")
  void resolverReturningNull()
  {
    final var parser = new MessageMatcherParser(null, name -> null);
    final var ex = assertThrowsExactly(MessageMatcherParserException.class,
        () -> parser.parseMessageMatcher("level(trace)"));

    assertEquals("unknown level 'trace'", ex.getErrorMessage());
    assertNull(ex.getCause());
  }
}
