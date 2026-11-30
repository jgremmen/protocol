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

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.formatter.html.HtmlProtocolFormatter.WithFontAwesome;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that CSS class names written into {@code class} attributes are restricted to ASCII letters, digits, {@code _}
 * and {@code -}, so they cannot break out of the attribute.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("HTML protocol formatter CSS class names")
class HtmlClassNameTest
{
  private static final ClassAttributeFormatter FORMATTER = new ClassAttributeFormatter();


  static Stream<Arguments> validClassNames()
  {
    return Stream.of(
        arguments(new String[] { "a" }, " class=\"a\""),
        arguments(new String[] { "a", "b" }, " class=\"a b\""),
        arguments(new String[] { "level-info", "fa_li", "Depth-0", "x9" }, " class=\"level-info fa_li Depth-0 x9\""),
        arguments(new String[] { null, "", "a" }, " class=\"a\""),
        arguments(new String[] { null, "" }, ""),
        arguments(new String[0], ""),
        arguments(null, "")
    );
  }


  @ParameterizedTest(name = "{1}")
  @MethodSource("validClassNames")
  @DisplayName("Valid class names are joined into a class attribute")
  void validClassNames(String[] classNames, String expected) {
    assertEquals(expected, FORMATTER.classFromArray(classNames));
  }


  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {
      "a\"", "x\" onclick=\"alert(1)", "a'b", "<b>", "a>b", "a&b", "a=b", "a.b", "a:b", "über", "a/b", "a\\b",
      " ", "a b", " a", "a\tb"
  })
  @DisplayName("Class names with other characters, including whitespace, are rejected")
  void invalidClassName(String className)
  {
    final var ex = assertThrowsExactly(IllegalArgumentException.class,
        () -> FORMATTER.classFromArray("valid", className));

    assertTrue(ex.getMessage().startsWith("invalid css class name '"), ex.getMessage());
  }


  @Test
  @DisplayName("A hook returning a class name with a quote is rejected when formatting")
  void invalidHookClassName()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.info().message("message");

    final var formatter = new HtmlProtocolFormatter<String>(new GuavaHtmlEncoder()) {
      @Override
      protected String messageLiClass(@NotNull MessageEntry<String> message) {
        return "x\" onclick=\"alert(1)";
      }
    };

    assertThrowsExactly(IllegalArgumentException.class, () -> protocol.format(formatter, any()));
  }


  @Test
  @DisplayName("A level whose name is not a valid class name is represented by its severity")
  void levelWithInvalidName()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final Level level = new Level() {
      @Override
      public int severity() {
        return 300;
      }

      @Override
      public String toString() {
        return "x\" onclick=\"alert(1)";
      }
    };

    protocol.add(level).message("message");

    final var html = protocol.format(new HtmlProtocolFormatter<>(new GuavaHtmlEncoder()), any());

    assertTrue(html.contains("class=\"level-300\""), html);
    assertFalse(html.contains("onclick"), html);
  }


  @Test
  @DisplayName("WithFontAwesome rejects icon class names which are not valid class names when formatting")
  void invalidIconClassName()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.info().message("message");

    final var formatter = new HtmlProtocolFormatter.WithFontAwesome<String>(new GuavaHtmlEncoder(),
        Map.of(INFO, Set.of("fa", "fa-info\" onclick=\"alert(1)", "fa-wrench")));
    final var ex = assertThrowsExactly(IllegalArgumentException.class, () -> protocol.format(formatter, any()));

    assertEquals("invalid css class name 'fa-info\" onclick=\"alert(1)'", ex.getMessage());
  }


  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = { "FA4_LEVEL_ICON_CLASSES", "FA5_LEVEL_ICON_CLASSES" })
  @DisplayName("WithFontAwesome renders the predefined icon class names as separate class names")
  void predefinedIconClassNames(String iconClasses)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.info().message("message");

    final var levelIconMap = "FA4_LEVEL_ICON_CLASSES".equals(iconClasses)
        ? WithFontAwesome.FA4_LEVEL_ICON_CLASSES
        : WithFontAwesome.FA5_LEVEL_ICON_CLASSES;
    final var html = protocol.format(new WithFontAwesome<>(new GuavaHtmlEncoder(), levelIconMap), any());

    assertTrue(html.contains("<i class=\"" + String.join(" ", levelIconMap.get(INFO)) + "\"></i>"), html);
  }




  /** Exposes the protected class attribute builder of the formatter. */
  private static final class ClassAttributeFormatter extends HtmlProtocolFormatter<String>
  {
    private ClassAttributeFormatter() {
      super(new GuavaHtmlEncoder());
    }


    @Override
    public @NotNull String classFromArray(String... classNames) {
      return super.classFromArray(classNames);
    }
  }
}
