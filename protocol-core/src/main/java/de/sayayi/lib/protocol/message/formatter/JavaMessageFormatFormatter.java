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

import java.text.MessageFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

import static java.util.Objects.requireNonNull;


/**
 * A {@link de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter MessageFormatter} that formats messages using
 * {@link MessageFormat} with indexed parameters.
 * <p>
 * Parsed message patterns are kept in a cache which holds the {@value #CACHE_SIZE} most recently used patterns. This
 * avoids parsing frequently used patterns over and over again, while message texts built from dynamic content cannot
 * make the cache grow without limit.
 * <p>
 * The message text is used as the format pattern. Values from external sources must therefore be passed as message
 * parameters and never be concatenated into the message text.
 * <p>
 * Instances are thread safe: access to the cache is synchronized and each message is formatted with a private copy of
 * the cached {@link MessageFormat}.
 *
 * @author Jeroen Gremmen
 * @since 0.7.0
 *
 * @see MessageFormat#format(String, Object...)
 */
public final class JavaMessageFormatFormatter extends AbstractIndexedMessageFormatter<String>
{
  /** Default instance using the system default locale. */
  public static final JavaMessageFormatFormatter INSTANCE = new JavaMessageFormatFormatter(Locale.getDefault());

  /** Maximum number of parsed message patterns kept in the cache. */
  static final int CACHE_SIZE = 256;

  /** Parsed message patterns by pattern text, in access order, limited to {@value #CACHE_SIZE} entries. */
  private final Map<String,MessageFormat> cache = new LinkedHashMap<>(64, 0.75f, true) {
    @Override
    protected boolean removeEldestEntry(Entry<String,MessageFormat> eldest) {
      return size() > CACHE_SIZE;
    }
  };

  /** Locale used for parsing and formatting message patterns. */
  private final Locale locale;


  /**
   * Creates a new formatter using the given locale.
   *
   * @param locale  locale to use for formatting, not {@code null}
   */
  public JavaMessageFormatFormatter(@NotNull Locale locale) {
    this.locale = requireNonNull(locale);
  }


  /** {@inheritDoc} */
  @Override
  protected @NotNull String formatMessage(@NotNull GenericMessage<String> message, @NotNull Object[] parameters)
  {
    final var pattern = message.getMessage();
    MessageFormat messageFormat;

    synchronized(cache) {
      messageFormat = cache.computeIfAbsent(pattern, p -> new MessageFormat(p, locale));
    }

    // MessageFormat is not thread-safe; format with a private copy instead of the shared cached instance
    return ((MessageFormat)messageFormat.clone()).format(parameters);
  }


  /**
   * Returns the number of parsed message patterns currently held in the cache.
   *
   * @return  number of cached message patterns
   */
  int getCacheSize()
  {
    synchronized(cache) {
      return cache.size();
    }
  }
}
