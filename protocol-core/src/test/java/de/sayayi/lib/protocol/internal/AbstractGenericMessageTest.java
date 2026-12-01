/*
 * Copyright 2019 Jeroen Gremmen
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

import de.sayayi.lib.protocol.message.GenericMessageWithId;
import de.sayayi.lib.protocol.util.ParameterMap;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.jetbrains.annotations.NotNull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Tests the common message implementation: parameters inherited from the parent parameter map, unmodifiable parameter
 * values and the creation time.
 *
 * @author Jeroen Gremmen
 * @since 0.2.2
 */
@DisplayName("Abstract generic message")
class AbstractGenericMessageTest
{
  @Test
  @DisplayName("Parameters of the parent parameter map are visible in the message")
  void parentParameters()
  {
    final var parameters = new ParameterMap();
    parameters.put("key", "value123");

    final var message = new TestMessage("msg", parameters);

    assertEquals("value123", message.getParameterValues().get("key"));
  }


  @Test
  @SuppressWarnings("DataFlowIssue")
  @DisplayName("The parameter values of a message cannot be modified")
  void parametersNotModifiable()
  {
    final var parameters = new ParameterMap();
    parameters.put("key", "value123");

    assertThrows(UnsupportedOperationException.class,
        () -> new TestMessage("msg", parameters).getParameterValues().put("key2", "test"));
  }


  @Test
  @DisplayName("The creation time of a message is not in the future")
  void creationTime()
  {
    final var message = new TestMessage("msg", null);
    assertTrue(System.currentTimeMillis() >= message.getTimeMillis());
  }


  
  
  static final class TestMessage extends AbstractGenericMessage<String>
  {
    TestMessage(@NotNull String message, ParameterMap parentParameterMap) {
      super(new GenericMessageWithId<>(message), parentParameterMap);
    }
  }
}