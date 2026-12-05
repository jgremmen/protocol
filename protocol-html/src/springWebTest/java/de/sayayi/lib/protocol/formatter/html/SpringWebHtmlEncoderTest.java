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
package de.sayayi.lib.protocol.formatter.html;

import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.SpringVersion;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Tests the Spring Web bridge. The tests run once for each supported Spring Web version (test suites
 * {@code springWeb6Test} and {@code springWeb7Test}), with no other HTML encoding library on the class path.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Spring Web html encoder")
class SpringWebHtmlEncoderTest
{
  @Test
  @DisplayName("The Spring Web version configured for the test suite is on the class path")
  void springVersion()
  {
    final var expectedVersion = System.getProperty("spring.version.expected");

    assertNotNull(expectedVersion, "system property spring.version.expected");
    assertEquals(expectedVersion, SpringVersion.getVersion());
  }


  @Test
  @DisplayName("getInstance() returns the Spring Web encoder")
  void getInstance() {
    assertInstanceOf(SpringWebHtmlEncoder.class, HtmlEncoder.getInstance());
  }


  @Test
  @DisplayName("Markup characters and quotes are encoded")
  void encodeHtml()
  {
    assertEquals("&lt;a href=&quot;x&quot;&gt;Tom &amp; Jerry&#39;s&lt;/a&gt;",
        new SpringWebHtmlEncoder().encodeHtml("<a href=\"x\">Tom & Jerry's</a>"));
  }


  @Test
  @DisplayName("The html formatter encodes message texts with the Spring Web encoder")
  void formatProtocol()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.info().message("a < b & c");

    assertTrue(protocol.format(new HtmlProtocolFormatter<>(), any()).contains("a &lt; b &amp; c"));
  }
}
