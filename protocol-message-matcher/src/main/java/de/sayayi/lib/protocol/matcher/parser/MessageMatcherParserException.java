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
package de.sayayi.lib.protocol.matcher.parser;

import de.sayayi.lib.protocol.exception.MessageMatcherException;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;


/**
 * Exception thrown if a message matcher or tag selector expression cannot be parsed.
 * <p>
 * Besides the complete exception message, it provides the error message and a visual representation of the error
 * location separately, e.g. for presenting them in a user interface.
 *
 * @author Jeroen Gremmen
 * @since 1.2.0  (refactored in 1.6.0)
 */
public final class MessageMatcherParserException extends MessageMatcherException
{
  /** Error message describing what went wrong during parsing. */
  private final String errorMessage;

  /** Visual representation of the location where the syntax error occurred. */
  private final String syntaxError;


  /**
   * Creates a new parser exception. The exception message consists of {@code errorMessage} and {@code syntaxError},
   * separated by a line break.
   *
   * @param errorMessage  error message describing what went wrong during parsing, not {@code null}
   * @param syntaxError   visual representation of the location where the syntax error occurred, not {@code null}
   * @param cause         underlying cause, or {@code null} if there is none
   *
   * @since 1.4.0
   */
  public MessageMatcherParserException(@NotNull String errorMessage, @NotNull String syntaxError, Exception cause)
  {
    super(errorMessage + '\n' + syntaxError, cause);

    this.errorMessage = errorMessage;
    this.syntaxError = syntaxError;
  }


  /**
   * Returns the error message describing what went wrong during parsing.
   *
   * @return  error message, never {@code null}
   *
   * @since 1.4.0
   */
  @Contract(pure = true)
  public @NotNull String getErrorMessage() {
    return errorMessage;
  }


  /**
   * Returns a visual representation of the location where the syntax error occurred during parsing.
   *
   * @return  syntax error, never {@code null}
   *
   * @since 1.4.0
   */
  @Contract(pure = true)
  public @NotNull String getSyntaxError() {
    return syntaxError;
  }
}
