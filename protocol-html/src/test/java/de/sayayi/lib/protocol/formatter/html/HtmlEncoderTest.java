/*
 * Copyright 2025 Jeroen Gremmen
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

import static org.junit.jupiter.api.Assertions.assertInstanceOf;


/**
 * Tests that {@link de.sayayi.lib.protocol.formatter.html.HtmlEncoder#getInstance() HtmlEncoder.getInstance()} returns
 * the encoder of the HTML library found on the class path.
 *
 * @author Jeroen Gremmen
 * @since 1.6.0
 */
@DisplayName("Html encoder")
class HtmlEncoderTest
{
  @Test
  @DisplayName("getInstance() returns the encoder of the HTML library found on the classpath")
  void getInstance() {
    assertInstanceOf(GuavaHtmlEncoder.class, HtmlEncoder.getInstance());
  }
}