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
package de.sayayi.lib.protocol;

import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.ToStringMessageFormatter;
import de.sayayi.lib.protocol.message.processor.MapMessageProcessor;
import de.sayayi.lib.protocol.message.processor.PropertiesMessageProcessor;
import de.sayayi.lib.protocol.message.processor.ResourceBundleMessageProcessor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ListResourceBundle;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ALWAYS;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that an unresolvable message key is reported as {@link ProtocolException} when the message is added, and that
 * the protocol is left unchanged.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Unresolvable messages")
class UnresolvableMessageTest
{
  static Stream<Arguments> factories()
  {
    final var properties = new Properties();
    properties.setProperty("KNOWN", "known message");

    final var bundle = new ListResourceBundle() {
      @Override
      protected Object[][] getContents() {
        return new Object[][] { { "KNOWN", "known message" } };
      }
    };

    return Stream.of(
        arguments("MapMessageProcessor", new GenericProtocolFactory<>(
            new MapMessageProcessor<>(Map.of("KNOWN", "known message")),
            ToStringMessageFormatter.IDENTITY)),
        arguments("PropertiesMessageProcessor", new GenericProtocolFactory<>(
            new PropertiesMessageProcessor(properties),
            ToStringMessageFormatter.IDENTITY)),
        arguments("ResourceBundleMessageProcessor", new GenericProtocolFactory<>(
            new ResourceBundleMessageProcessor(bundle),
            ToStringMessageFormatter.IDENTITY))
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("factories")
  @DisplayName("message() with an unknown key throws and adds no message")
  void unknownMessageKey(String description, ProtocolFactory<String> factory)
  {
    final var protocol = factory.createProtocol();
    protocol.info().message("KNOWN");

    assertThrowsExactly(ProtocolException.class, () -> protocol.error().message("UNKNOWN"));
    assertEquals(1, protocol.getVisibleEntryCount(any()));
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("factories")
  @DisplayName("message() with an unknown key in a group throws and adds no message")
  void unknownMessageKeyInGroup(String description, ProtocolFactory<String> factory)
  {
    final var group = factory.createProtocol().createGroup();

    assertThrowsExactly(ProtocolException.class, () -> group.error().message("UNKNOWN"));
    assertEquals(0, group.getVisibleEntryCount(any()));
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("factories")
  @DisplayName("setGroupMessage() with an unknown key throws and keeps the current group message")
  void unknownGroupMessageKey(String description, ProtocolFactory<String> factory)
  {
    final var protocol = factory.createProtocol();
    final var group = protocol.createGroup().setVisibility(SHOW_HEADER_ALWAYS);
    group.setGroupMessage("KNOWN");
    group.info().message("KNOWN");

    assertThrowsExactly(ProtocolException.class, () -> group.setGroupMessage("UNKNOWN"));
    assertEquals("known message", groupHeaderMessage(protocol));
  }


  private static String groupHeaderMessage(Protocol<String> protocol)
  {
    for(var iterator = protocol.iterator(any()); iterator.hasNext();)
      if (iterator.next() instanceof GroupStartEntry<String> groupStart)
        return groupStart.getGroupMessage().getMessage();

    throw new AssertionError("group header not found");
  }
}
