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
package de.sayayi.lib.protocol.html.modulepath;

import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.html.GuavaHtmlEncoder;
import de.sayayi.lib.protocol.formatter.html.HtmlEncoder;
import de.sayayi.lib.protocol.formatter.html.HtmlProtocolFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Tests the html formatter module on the module path, with Guava as optional html encoding library.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Html formatter on the module path")
class HtmlModuleTest
{
  @Test
  @DisplayName("The html encoder for the optional Guava module is detected")
  void guavaEncoderDetected() {
    assertInstanceOf(GuavaHtmlEncoder.class, HtmlEncoder.getInstance());
  }


  @Test
  @DisplayName("A protocol is formatted as html with encoded message texts")
  void formatProtocol()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.info().message("a < b");

    assertTrue(protocol.format(new HtmlProtocolFormatter<>(), any()).contains("a &lt; b"));
  }
}
