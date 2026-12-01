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
package de.sayayi.lib.protocol.message.processor;

import de.sayayi.lib.protocol.ProtocolFactory.MessageProcessor;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.message.GenericMessageWithId;

import org.jetbrains.annotations.NotNull;

import java.util.Properties;

import static java.util.Objects.requireNonNull;


/**
 * A {@link MessageProcessor} implementation that resolves messages from a {@link Properties} instance. Each property
 * key is used to look up the corresponding message string.
 *
 * @author Jeroen Gremmen
 * @since 0.7.0
 */
public final class PropertiesMessageProcessor implements MessageProcessor<String>
{
  /** Properties providing the message strings; later changes to them are visible to this processor. */
  private final @NotNull Properties properties;


  /**
   * Creates a new properties-based message processor backed by the given properties.
   *
   * @param properties  properties containing message key/value pairs, not {@code null}
   */
  public PropertiesMessageProcessor(@NotNull Properties properties) {
    this.properties = requireNonNull(properties);
  }


  /**
   * {@inheritDoc}
   * <p>
   * Looks up the message string by the given key in the backing properties.
   *
   * @param key  property key to look up, not {@code null}
   *
   * @return  the message string paired with its key, never {@code null}
   *
   * @throws ProtocolException  if no property is defined for the given key
   */
  @Override
  public @NotNull MessageWithId<String> processMessage(@NotNull String key)
  {
    var message = properties.getProperty(requireNonNull(key, "key must not be null"));
    if (message == null)
      throw new ProtocolException("missing property message for key '" + key + "'");

    return new GenericMessageWithId<>(key, message);
  }
}
