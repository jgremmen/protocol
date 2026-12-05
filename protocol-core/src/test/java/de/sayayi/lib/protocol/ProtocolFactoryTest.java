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
package de.sayayi.lib.protocol;

import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.GenericMessageWithId;
import de.sayayi.lib.protocol.message.formatter.ToStringMessageFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;


/**
 * Tests that a protocol factory processes messages with its message processor.
 *
 * @author Jeroen Gremmen
 * @since 0.1.0
 */
@DisplayName("Protocol factory")
class ProtocolFactoryTest
{
  @Test
  @DisplayName("Messages are processed by the factory's message processor")
  void processMessage()
  {
    final var factory = new GenericProtocolFactory<>(message -> new GenericMessageWithId<>(message + "(ok)"),
        ToStringMessageFormatter.IDENTITY);
    final var protocol = factory.createProtocol().debug().message("msg");
    final var iterator = protocol.iterator(is(LOWEST));

    iterator.next();  // protocol start

    assertEquals("msg(ok)", ((MessageEntry<String>)iterator.next()).getMessage());
  }


  @Test
  @DisplayName("The detected message matcher is shared by factories using the same class loader")
  void detectedMessageMatcherIsCached()
  {
    final var classLoader = ProtocolFactoryTest.class.getClassLoader();

    //noinspection EqualsWithItself
    assertSame(
        DetectingProtocolFactory.detect(classLoader),
        DetectingProtocolFactory.detect(classLoader));
  }




  /** Exposes the protected message matcher detection of {@link GenericProtocolFactory}. */
  private static final class DetectingProtocolFactory extends GenericProtocolFactory<String>
  {
    private DetectingProtocolFactory() {
      super(GenericMessageWithId::new, ToStringMessageFormatter.IDENTITY);
    }


    static ProtocolMessageMatcher detect(ClassLoader classLoader) {
      return detectMessageMatcher(classLoader);
    }
  }
}
