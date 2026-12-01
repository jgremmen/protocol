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

import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasMessage;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Tests {@link de.sayayi.lib.protocol.message.processor.StringMessageProcessor StringMessageProcessor}: the message
 * string is used as both message and id, {@code null} messages are rejected and messages of a string protocol factory
 * can be matched by their text.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("String message processor")
class StringMessageProcessorTest
{
  @Test
  @DisplayName("processMessage() uses the message string as both message and id")
  void processMessageUsesStringAsId()
  {
    final var messageWithId = StringMessageProcessor.INSTANCE.processMessage("Upload complete");

    assertEquals("Upload complete", messageWithId.id());
    assertEquals("Upload complete", messageWithId.message());
  }


  @Test
  @DisplayName("getIdFromMessage() returns the message string itself")
  void getIdFromMessageReturnsString() {
    assertEquals("Upload complete", StringMessageProcessor.INSTANCE.getIdFromMessage("Upload complete"));
  }


  @Test
  @DisplayName("processMessage() rejects a null message")
  @SuppressWarnings("DataFlowIssue")
  void processMessageRejectsNull() {
    assertThrows(NullPointerException.class, () -> StringMessageProcessor.INSTANCE.processMessage(null));
  }


  @Test
  @DisplayName("Messages added via message() and withMessage() get the message string as id")
  void protocolMessagesUseStringAsId()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();

    assertEquals("processed", protocol.info().message("processed").getMessageId());
    assertEquals("direct", protocol.info().withMessage("direct").getMessageId());
  }


  @Test
  @DisplayName("hasMessage() matches messages of a string protocol factory by their text")
  void hasMessageMatchesByText()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.info().message("Upload complete");

    assertTrue(protocol.matches(hasMessage("Upload complete")));
    assertFalse(protocol.matches(hasMessage("Upload failed")));
  }
}
