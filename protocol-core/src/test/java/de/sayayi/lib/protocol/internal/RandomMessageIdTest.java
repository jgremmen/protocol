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
package de.sayayi.lib.protocol.internal;

import de.sayayi.lib.protocol.ProtocolFactory.MessageProcessor;
import de.sayayi.lib.protocol.message.GenericMessageWithId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Tests that {@link RandomMessageId} generates valid, unique random UUIDs, and that the message id generation of
 * {@link MessageProcessor#getIdFromMessage(Object)} and {@link GenericMessageWithId} uses it.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Random message ids")
class RandomMessageIdTest
{
  @Test
  @DisplayName("Ids are version 4 UUIDs with the IETF variant in canonical form")
  void validUuid()
  {
    for(var n = 0; n < 1000; n++)
    {
      final var id = RandomMessageId.next();
      final var uuid = UUID.fromString(id);

      assertEquals(4, uuid.version());
      assertEquals(2, uuid.variant());
      assertEquals(id, uuid.toString());
    }
  }


  @Test
  @DisplayName("Ids are unique")
  void uniqueIds()
  {
    final var ids = new HashSet<String>();

    for(var n = 0; n < 1_000_000; n++)
      assertTrue(ids.add(RandomMessageId.next()));
  }


  @Test
  @DisplayName("Default message processor ids and generic message ids are random UUIDs")
  void generatedIds()
  {
    final MessageProcessor<String> processor = GenericMessageWithId::new;

    assertEquals(4, UUID.fromString(processor.getIdFromMessage("msg")).version());
    assertEquals(4, UUID.fromString(processor.processMessage("msg").id()).version());
  }
}
