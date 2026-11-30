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
package de.sayayi.lib.protocol.message.processor;

import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory.MessageProcessor;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.ToStringMessageFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the message processors that look up message texts by message code.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Map and properties message processors")
class MessageProcessorTest
{
  private static final Map<String,String> MESSAGES = Map.of(
      "001", "Message 1",
      "002", "Message 2",
      "003", "Message 3");


  static Stream<Arguments> messageProcessors()
  {
    final var properties = new Properties();
    properties.putAll(MESSAGES);

    return Stream.of(
        arguments("MapMessageProcessor", new MapMessageProcessor<>(MESSAGES)),
        arguments("PropertiesMessageProcessor", new PropertiesMessageProcessor(properties)));
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("messageProcessors")
  @DisplayName("Message codes are resolved to the message text and keep the code as id")
  void knownMessages(String name, MessageProcessor<String> messageProcessor)
  {
    final var protocol = createProtocol(messageProcessor);

    assertEquals("Message 1", protocol.warn().message("001").getMessage());
    assertEquals("Message 2", protocol.debug().message("002").getMessage());
    assertEquals("003", protocol.info().message("003").getMessageId());
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("messageProcessors")
  @DisplayName("An unknown message code throws a ProtocolException")
  void unknownMessage(String name, MessageProcessor<String> messageProcessor)
  {
    final var protocol = createProtocol(messageProcessor);

    assertThrows(ProtocolException.class, () -> protocol.warn().message("004"));
  }


  private static @NotNull Protocol<String> createProtocol(@NotNull MessageProcessor<String> messageProcessor) {
    return new GenericProtocolFactory<>(messageProcessor, ToStringMessageFormatter.IDENTITY).createProtocol();
  }
}
