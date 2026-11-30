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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static java.util.Locale.ROOT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


/**
 * @author Jeroen Gremmen
 * @since 0.7.0
 */
@DisplayName("Java MessageFormat formatter")
class JavaMessageFormatFormatterTest
{
  @Test
  @DisplayName("A message with one indexed parameter is formatted from an array or from named parameters")
  void indexedParameter()
  {
    final var formatter = new JavaMessageFormatFormatter(ROOT);

    @SuppressWarnings("unchecked")
    final var message = (GenericMessage<String>)mock(GenericMessage.class);
    when(message.getMessage()).thenReturn("this is a {0}");

    assertEquals("this is a message", formatter.formatMessage(message, new Object[] { "message" }));

    when(message.getParameterValues()).thenReturn(Map.of("0", "test"));

    assertEquals("this is a test", formatter.formatMessage(message));
  }


  @Test
  @DisplayName("Format specifiers are applied and non-numeric parameter names are ignored")
  void formatSpecifiers()
  {
    final var formatter = new JavaMessageFormatFormatter(ROOT);

    @SuppressWarnings("unchecked")
    final var message = (GenericMessage<String>)mock(GenericMessage.class);
    when(message.getMessage()).thenReturn("{3} = {0,number,#.####}");

    final var parameters = new HashMap<String,Object>();
    parameters.put("0", 3.141592);
    parameters.put("dummy", "lorem ipsum");  // this parameter should be ignored properly
    parameters.put("3", "pi");

    when(message.getParameterValues()).thenReturn(parameters);

    assertEquals("pi = 3.1416", formatter.formatMessage(message));
  }
}