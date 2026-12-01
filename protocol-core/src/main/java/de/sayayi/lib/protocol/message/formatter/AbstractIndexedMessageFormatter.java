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

import static java.lang.Integer.parseInt;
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
      try {
        var i = parseInt(parametersEntry.getKey());

        if (i >> 5 == 0)  // 0..31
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
      } catch(NumberFormatException ignored) {
      }
    }

    return formatMessage(message, parameters);
  }


  /**
   * Formats a message with its parameters provided as an indexed array.
   * <p>
   * Message parameters are collected into an {@code Object[]} by using the parameter name as an index in the array. The
   * resulting array has a size of at least {@code 4}; if the largest index found does not fit, the size is the smallest
   * power of two greater than that index. The array may therefore be longer than the largest index + 1. In order to
   * prevent large numbers leading to allocating huge amounts of memory, the maximum index taken into account is
   * {@code 31}. Parameters whose names are not integers in the range {@code 0..31} are ignored.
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
