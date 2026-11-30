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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.function.Function;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.formatter.html.HtmlProtocolFormatter.WithFontAwesome.FA4_LEVEL_ICON_CLASSES;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that an explicitly passed {@link HtmlEncoder} is used instead of the shared default encoder.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Explicit html encoder")
class ExplicitHtmlEncoderTest
{
  /** Encoder which marks every encoded text, so its use can be detected in the output. */
  private static final HtmlEncoder MARKING_ENCODER = new HtmlEncoder() {
    @Override
    public @NotNull String encodeHtml(@NotNull String text) {
      return "[encoded:" + text + ']';
    }
  };


  static Stream<Arguments> formatters()
  {
    return Stream.of(
        arguments("HtmlProtocolFormatter(encoder)",
            (Function<HtmlEncoder,HtmlProtocolFormatter<String>>)HtmlProtocolFormatter::new),
        arguments("WithFontAwesome(encoder, levelIconMap)",
            (Function<HtmlEncoder,HtmlProtocolFormatter<String>>)
                encoder -> new HtmlProtocolFormatter.WithFontAwesome<>(encoder, FA4_LEVEL_ICON_CLASSES))
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("formatters")
  @DisplayName("The formatter encodes message and group texts with the explicit encoder")
  void explicitEncoderIsUsed(String description, Function<HtmlEncoder,HtmlProtocolFormatter<String>> constructor)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();

    protocol.info().message("<message>");
    protocol.createGroup().setGroupMessage("<group>").info().message("<nested>");

    final var html = protocol.format(constructor.apply(MARKING_ENCODER), any());

    assertTrue(html.contains("[encoded:<message>]"), html);
    assertTrue(html.contains("[encoded:<group>]"), html);
    assertTrue(html.contains("[encoded:<nested>]"), html);
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("formatters")
  @DisplayName("The formatter rejects a null encoder")
  void nullEncoderIsRejected(String description, Function<HtmlEncoder,HtmlProtocolFormatter<String>> constructor)
  {
    assertEquals("encoder must not be null",
        assertThrowsExactly(NullPointerException.class, () -> constructor.apply(null)).getMessage());
  }
}
