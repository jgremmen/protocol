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
package de.sayayi.lib.protocol.message.format.modulepath;

import de.sayayi.lib.message.MessageSupportFactory;
import de.sayayi.lib.message.formatter.DefaultFormatterService;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.format.MessageAccessorMessageProcessor;
import de.sayayi.lib.protocol.message.format.MessageFormatFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;


/**
 * Tests the message format integration module on the module path.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Message format integration on the module path")
class MessageFormatModuleTest
{
  @Test
  @DisplayName("A message code is resolved and formatted with its parameters")
  void messageByCode()
  {
    final var messageSupport = MessageSupportFactory
        .create(DefaultFormatterService.getSharedInstance())
        .setLocale(Locale.ROOT)
        .addMessage("GREETING", "Hello %{name}!");
    final var formatter = new MessageFormatFormatter(messageSupport);
    final var protocol = new GenericProtocolFactory<>(
        new MessageAccessorMessageProcessor(messageSupport.getMessageAccessor()), formatter).createProtocol();

    assertEquals("Hello World!", formatter.formatMessage(protocol.info().message("GREETING").with("name", "World")));
  }
}
