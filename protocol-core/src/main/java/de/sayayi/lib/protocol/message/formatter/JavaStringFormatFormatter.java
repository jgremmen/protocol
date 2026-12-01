/*
 * Copyright 2020 Jeroen Gremmen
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
package de.sayayi.lib.protocol.message.formatter;

import de.sayayi.lib.protocol.Protocol.GenericMessage;

import org.jetbrains.annotations.NotNull;

import java.util.Locale;

import static java.util.Objects.requireNonNull;


/**
 * A {@link de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter MessageFormatter} that formats
 * messages using {@link String#format(Locale, String, Object...)} with indexed parameters.
 * <p>
 * The message text is used as the format pattern. Values from external sources must therefore be passed as message
 * parameters and never be concatenated into the message text.
 * <p>
 * Instances are immutable and thread safe.
 *
 * @author Jeroen Gremmen
 * @since 0.7.0
 *
 * @see String#format(Locale, String, Object...)
 */
public final class JavaStringFormatFormatter extends AbstractIndexedMessageFormatter<String>
{
  /** Default instance using the system default locale. */
  public static final JavaStringFormatFormatter INSTANCE = new JavaStringFormatFormatter(Locale.getDefault());

  /** Locale used for formatting. */
  private final Locale locale;


  /**
   * Creates a new formatter using the given locale.
   *
   * @param locale  locale to use for formatting, not {@code null}
   */
  public JavaStringFormatFormatter(@NotNull Locale locale) {
    this.locale = requireNonNull(locale);
  }


  /** {@inheritDoc} */
  @Override
  protected @NotNull String formatMessage(@NotNull GenericMessage<String> message, @NotNull Object[] parameters) {
    return String.format(locale, message.getMessage(), parameters);
  }
}
