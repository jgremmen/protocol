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
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import static java.util.Arrays.copyOf;


/**
 * Abstract class for message formatters that require the parameters to be provided in an {@code Object[]}.
 *
 * @param <M>  internal message object type
 *
 * @author Jeroen Gremmen
 * @since 0.7.0
 */
public abstract class AbstractIndexedMessageFormatter<M> implements MessageFormatter<M>
{
  /** Largest parameter index taken into account. */
  private static final int MAX_INDEX = 31;


  /**
   * {@inheritDoc}
   * <p>
   * The message parameters are collected into an array and passed to {@link #formatMessage(GenericMessage, Object[])}.
   */
  @Override
  public final @NotNull String formatMessage(@NotNull GenericMessage<M> message)
  {
    var parameters = new Object[4];

    for(var parametersEntry: message.getParameterValues().entrySet())
    {
      final var i = parameterIndex(parametersEntry.getKey());
      if (i >= 0)
      {
        if (i >= parameters.length)
        {
          int n = i;
          n |= n >> 1;
          n |= n >> 2;
          n |= n >> 4;

          parameters = copyOf(parameters, n + 1);
        }

        parameters[i] = parametersEntry.getValue();
      }
    }

    return formatMessage(message, parameters);
  }


  /**
   * Returns the array index for a parameter name. The name is an index if it consists of ASCII digits only and its value
   * is not greater than {@value #MAX_INDEX}; leading zeros are allowed.
   *
   * @param parameterName  parameter name, not {@code null}
   *
   * @return  array index in the range {@code 0..}{@value #MAX_INDEX}, or {@code -1} if the name is not an index
   */
  @Contract(pure = true)
  private static int parameterIndex(@NotNull String parameterName)
  {
    final var length = parameterName.length();
    if (length == 0)
      return -1;

    var index = 0;

    for(int n = 0; n < length; n++)
    {
      final var c = parameterName.charAt(n);

      // the range check after each digit also prevents an overflow for long names
      if (c < '0' || c > '9' || (index = index * 10 + (c - '0')) > MAX_INDEX)
        return -1;
    }

    return index;
  }


  /**
   * Formats a message with its parameters provided as an indexed array.
   * <p>
   * Message parameters are collected into an {@code Object[]} by using the parameter name as an index in the array. The
   * resulting array has a size of at least {@code 4}; if the largest index found does not fit, the size is the smallest
   * power of two greater than that index. The array may therefore be longer than the largest index + 1. In order to
   * prevent large numbers leading to allocating huge amounts of memory, the maximum index taken into account is
   * {@code 31}. A parameter name is used as index if it consists of ASCII digits only (leading zeros are allowed) and
   * its value is in the range {@code 0..31}. Parameters with other names are ignored.
   * <br>
   * Missing indices will be initialized with {@code null} in the resulting array.
   *
   * @param message     message to format, not {@code null}
   * @param parameters  indexed message parameters, not {@code null}
   *
   * @return  formatted message
   */
  @Contract(pure = true)
  protected abstract @NotNull String formatMessage(@NotNull GenericMessage<M> message, @NotNull Object[] parameters);
}
