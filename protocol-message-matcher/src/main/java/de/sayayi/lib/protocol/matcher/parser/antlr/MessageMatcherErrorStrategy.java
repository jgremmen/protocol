/*
 * Copyright 2022 Jeroen Gremmen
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
package de.sayayi.lib.protocol.matcher.parser.antlr;

import org.antlr.v4.runtime.ANTLRErrorStrategy;
import org.antlr.v4.runtime.DefaultErrorStrategy;
import org.antlr.v4.runtime.InputMismatchException;
import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.Vocabulary;
import org.antlr.v4.runtime.misc.IntervalSet;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashSet;
import java.util.Set;

import static java.util.stream.Collectors.toCollection;
import static org.antlr.v4.runtime.Token.EOF;


/**
 * ANTLR error strategy producing readable syntax error messages for matcher and tag selector expressions. Input
 * mismatches list the expected tokens by their display names, but only if there are at most 4 of them, and the end of
 * the input is reported as {@code "end of matcher"}.
 * <p>
 * The strategy is stateless and shared by all parsers through {@link #INSTANCE}.
 *
 * @author Jeroen Gremmen
 * @since 1.2.0  (refactored in 1.6.0)
 */
@ApiStatus.Internal
public final class MessageMatcherErrorStrategy extends DefaultErrorStrategy
{
  /** Shared error strategy instance. */
  public static final ANTLRErrorStrategy INSTANCE = new MessageMatcherErrorStrategy();

  /** Display name used for the end of the input. */
  private static final String EOF_DISPLAY_NAME = "end of matcher";


  /** Creates the shared instance; use {@link #INSTANCE} to obtain it. */
  private MessageMatcherErrorStrategy() {
  }


  /**
   * {@inheritDoc}
   * <p>
   * The message lists the expected tokens if there are at most 4 of them. A mismatch at the end of the input is
   * reported as an incomplete matcher.
   */
  @Override
  protected void reportInputMismatch(Parser recognizer, InputMismatchException ex)
  {
    final var expectedTokens = ex.getExpectedTokens();
    final var offendingToken = ex.getOffendingToken();

    if (isEOFToken(offendingToken))
    {
      // don't confuse user with a long list of tokens
      if (expectedTokens.size() <= 4)
      {
        recognizer.notifyErrorListeners(offendingToken,
            "incomplete matcher; expecting " +
            tokenList(expectedTokens, recognizer.getVocabulary()) + " at end", ex);
      }
      else
        recognizer.notifyErrorListeners(offendingToken, "incomplete matcher", ex);
    }
    else
    {
      final var offendingTokenText = getTokenErrorDisplay(offendingToken);

      if (expectedTokens.size() <= 4)
      {
        recognizer.notifyErrorListeners(offendingToken,
            "mismatched input " + offendingTokenText + "; expecting " +
            tokenList(expectedTokens, recognizer.getVocabulary()), ex);
      }
      else
      {
        recognizer.notifyErrorListeners(offendingToken,
            "mismatched input " + offendingTokenText, ex);
      }
    }
  }


  /**
   * {@inheritDoc}
   * <p>
   * The end of the input is displayed as {@code "end of matcher"}.
   */
  @Contract(pure = true)
  protected String getTokenErrorDisplay(Token t) {
    return isEOFToken(t) ? EOF_DISPLAY_NAME : super.getTokenErrorDisplay(t);
  }


  /**
   * Tells whether the given token marks the end of the input.
   *
   * @param t  token to check, or {@code null}
   *
   * @return  {@code true} if {@code t} is the end of input token, {@code false} otherwise
   */
  @Contract(pure = true)
  private boolean isEOFToken(Token t) {
    return t != null && t.getType() == EOF;
  }


  /**
   * Builds a readable list of the given tokens, e.g. {@code "'(', string or identifier"}.
   *
   * @param tokens      tokens to list, not {@code null}
   * @param vocabulary  vocabulary providing the token display names, not {@code null}
   *
   * @return  comma separated list of token display names, with the last two names joined by {@code "or"}
   */
  @Contract(pure = true)
  private @NotNull String tokenList(@NotNull IntervalSet tokens, @NotNull Vocabulary vocabulary)
  {
    final var list = new StringBuilder();

    for(var tokenNameIterator = getTokenDisplayNames(tokens, vocabulary).iterator();
        tokenNameIterator.hasNext();)
    {
      final var tokenName = tokenNameIterator.next();

      if (!list.isEmpty())
        list.append(tokenNameIterator.hasNext() ? ", " : " or ");

      list.append(tokenName);
    }

    return list.toString();
  }


  /**
   * Returns the display names of the given tokens, omitting tokens without a display name.
   *
   * @param tokens      tokens to get the display names for, not {@code null}
   * @param vocabulary  vocabulary providing the token display names, not {@code null}
   *
   * @return  display names in token order, never {@code null}
   */
  @Contract(pure = true)
  private @NotNull Set<String> getTokenDisplayNames(@NotNull IntervalSet tokens, @NotNull Vocabulary vocabulary)
  {
    return tokens.toSet()
        .stream()
        .map(vocabulary::getDisplayName)
        .filter(s -> s != null && !s.isEmpty())
        .collect(toCollection(LinkedHashSet::new));
  }
}
