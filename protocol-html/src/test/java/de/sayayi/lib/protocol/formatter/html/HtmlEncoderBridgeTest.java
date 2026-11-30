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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.jetbrains.annotations.NotNull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.platform.commons.support.ReflectionSupport.findMethod;
import static org.junit.platform.commons.support.ReflectionSupport.invokeMethod;


/**
 * Tests that the bridge to an HTML encoding library found on the class path is created and linked eagerly, and that a
 * bridge which cannot be initialized is reported instead of silently skipped.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Html encoder bridge creation")
class HtmlEncoderBridgeTest
{
  private static Object createBridge(@NotNull String libraryClassName, @NotNull String bridgeClassName)
  {
    final var createBridge = findMethod(HtmlEncoder.class, "createBridge", String.class, String.class)
        .orElseThrow(() -> new AssertionError("createBridge not found"));

    return invokeMethod(createBridge, null, libraryClassName, bridgeClassName);
  }


  @Test
  @DisplayName("The bridge to a library on the class path is created and linked")
  void bridgeForAvailableLibrary()
  {
    final var encoder = assertInstanceOf(GuavaHtmlEncoder.class,
        createBridge("com.google.common.html.HtmlEscapers", "GuavaHtmlEncoder"));

    assertEquals("&lt;b&gt;", encoder.encodeHtml("<b>"));
  }


  @Test
  @DisplayName("A bridge which cannot be linked against its library is reported")
  void bridgeWithoutLibrary()
  {
    // Spring Web is not on the test class path, so the bridge fails when it is linked
    final var ex = assertThrowsExactly(IllegalStateException.class,
        () -> createBridge("org.springframework.web.util.HtmlUtils", "SpringWebHtmlEncoder"));

    assertEquals("failed to initialize html encoder SpringWebHtmlEncoder for org.springframework.web.util.HtmlUtils",
        ex.getMessage());
    assertInstanceOf(NoClassDefFoundError.class, ex.getCause());
  }


  @Test
  @DisplayName("A missing bridge class is reported")
  void missingBridge()
  {
    final var ex = assertThrowsExactly(IllegalStateException.class,
        () -> createBridge("com.google.common.html.HtmlEscapers", "MissingHtmlEncoder"));

    assertInstanceOf(ClassNotFoundException.class, ex.getCause());
  }
}
