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
package de.sayayi.lib.protocol.message.format;

import de.sayayi.lib.message.MessageSupport.ConfigurableMessageSupport;
import de.sayayi.lib.message.MessageSupportFactory;
import de.sayayi.lib.message.formatter.DefaultFormatterService;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.message.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests resolving protocol messages with {@link MessageAccessorMessageProcessor} and formatting them with
 * {@link MessageFormatFormatter}.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Message format integration")
class MessageFormatIntegrationTest
{
  private ConfigurableMessageSupport messageSupport;
  private MessageFormatFormatter formatter;


  @BeforeEach
  void createMessageSupport()
  {
    messageSupport = MessageSupportFactory
        .create(DefaultFormatterService.getSharedInstance())
        .setLocale(Locale.ROOT)
        .addMessage("GREETING", "Hello %{name}!")
        .addMessage("COUNT", "%{n} items");
    formatter = new MessageFormatFormatter(messageSupport);
  }


  private @NotNull Protocol<Message> createProtocol(boolean parserFallback)
  {
    return new GenericProtocolFactory<>(
        new MessageAccessorMessageProcessor(messageSupport.getMessageAccessor(), parserFallback), formatter)
        .createProtocol();
  }


  static Stream<Arguments> parserFallback() {
    return Stream.of(arguments("without parser fallback", false), arguments("with parser fallback", true));
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("parserFallback")
  @DisplayName("A message code is resolved from the message accessor and formatted with its parameters")
  void messageByCode(String description, boolean parserFallback)
  {
    final var message = createProtocol(parserFallback).info().message("GREETING").with("name", "World");

    assertEquals("GREETING", message.getMessageId());
    assertEquals("Hello World!", formatter.formatMessage(message));
  }


  @Test
  @DisplayName("An unknown message code is rejected without parser fallback")
  void unknownCodeWithoutFallback()
  {
    final var protocol = createProtocol(false);

    assertEquals("missing message in bundle for code 'Hello %{name}'",
        assertThrowsExactly(ProtocolException.class, () -> protocol.info().message("Hello %{name}")).getMessage());
  }


  @Test
  @DisplayName("An unknown message code is parsed as an inline message format with parser fallback")
  void unknownCodeWithFallback()
  {
    final var message = createProtocol(true).info().message("Bye %{name}").with("name", "Moon");

    assertEquals("Bye Moon", formatter.formatMessage(message));
    assertNotEquals("Bye %{name}", message.getMessageId());
  }


  @Test
  @DisplayName("An invalid inline message format is reported as a protocol exception")
  void invalidInlineMessageFormat()
  {
    final var protocol = createProtocol(true);
    final var ex = assertThrowsExactly(ProtocolException.class, () -> protocol.info().message("%{name"));

    assertNotNull(ex.getCause());
  }


  @Test
  @DisplayName("Codes declared invalid by isInvalidMessageCode are not looked up")
  void invalidMessageCode()
  {
    final var processor = new MessageAccessorMessageProcessor(messageSupport.getMessageAccessor(), true) {
      @Override
      protected boolean isInvalidMessageCode(@NotNull String codeOrMessageFormat) {
        return true;
      }
    };
    final var message = new GenericProtocolFactory<>(processor, formatter)
        .createProtocol().info().message("COUNT").with("n", 3);

    // "COUNT" is parsed as an inline message instead of being resolved as a message code
    assertEquals("COUNT", formatter.formatMessage(message));
  }


  @Test
  @DisplayName("The id of a message with code is its code")
  void idFromMessageWithCode()
  {
    final var processor = new MessageAccessorMessageProcessor(messageSupport.getMessageAccessor());
    final var message = messageSupport.getMessageAccessor().getMessageByCode("COUNT");

    assertInstanceOf(Message.WithCode.class, message);
    assertEquals("COUNT", processor.getIdFromMessage(message));
  }
}
