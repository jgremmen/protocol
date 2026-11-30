/*
 * Copyright 2021 Jeroen Gremmen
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

import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.ToStringMessageFormatter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;


/**
 * @author Jeroen Gremmen
 */
@DisplayName("Properties message processor")
class PropertiesMessageProcessorTest
{
  private static PropertiesMessageProcessor messageProcessor;


  @BeforeAll
  static void init()
  {
    final var messageMap = new Properties();
    messageMap.setProperty("001", "Message 1");
    messageMap.setProperty("002", "Message 2");
    messageMap.setProperty("003", "Message 3");

   messageProcessor = new PropertiesMessageProcessor(messageMap);
  }


  @Test
  @DisplayName("Message codes are resolved to the property value and keep the code as id")
  void knownMessages()
  {
    final var factory = new GenericProtocolFactory<>(messageProcessor, ToStringMessageFormatter.IDENTITY);
    final var protocol = factory.createProtocol();

    assertEquals("Message 1", protocol.warn().message("001").getMessage());
    assertEquals("Message 2", protocol.debug().message("002").getMessage());
    assertEquals("003", protocol.info().message("003").getMessageId());
  }


  @Test
  @DisplayName("An unknown message code throws a ProtocolException")
  void unknownMessage()
  {
    final var factory = new GenericProtocolFactory<>(messageProcessor, ToStringMessageFormatter.IDENTITY);
    final var protocol = factory.createProtocol();

    assertThrows(ProtocolException.class, () -> protocol.warn().message("004"));
  }
}