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
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the conversion of levels to the {@code level-*} CSS class of the HTML protocol formatter. The result must not depend on the default locale (e.g. the Turkish
 * locale lower-cases {@code INFO} to {@code ınfo} with a dotless i), and levels without their own
 * {@code toString()} implementation must be represented by their severity.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("HTML protocol formatter level CSS classes")
class HtmlLevelClassTest
{
  private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");

  private Locale originalDefaultLocale;


  @BeforeEach
  void saveDefaultLocale() {
    originalDefaultLocale = Locale.getDefault();
  }


  @AfterEach
  void restoreDefaultLocale() {
    Locale.setDefault(originalDefaultLocale);
  }


  static Stream<Arguments> levelNameCases()
  {
    return Stream.of(TURKISH, Locale.ROOT).flatMap(locale -> Stream.of(
        arguments("shared level DEBUG", DEBUG, "level-debug", locale),
        arguments("shared level INFO", INFO, "level-info", locale),
        arguments("shared level WARN", WARN, "level-warn", locale),
        arguments("shared level ERROR", ERROR, "level-error", locale),
        arguments("shared level LOWEST", LOWEST, "level-lowest", locale),
        arguments("shared level HIGHEST", HIGHEST, "level-highest", locale),
        arguments("custom enum level VERBOSE", CustomLevel.VERBOSE, "level-verbose", locale),
        arguments("custom class with toString() 'TRACE-INFO'", new NamedLevel("TRACE-INFO", 50), "level-trace-info", locale),
        arguments("lambda level without toString()", (Level)() -> 250, "level-250", locale),
        arguments("custom class with toString() containing a quote",
            new NamedLevel("x\" onclick=\"alert(1)", 300), "level-300", locale),
        arguments("custom class with toString() containing a space", new NamedLevel("MY LEVEL", 150), "level-150",
            locale),
        arguments("custom class with toString() containing non-ASCII letters", new NamedLevel("ÜBEL", 600),
            "level-600", locale),
        arguments("custom class with empty toString()", new NamedLevel("", 75), "level-75", locale)
    ));
  }

  @ParameterizedTest(name = "{0} with default locale ''{3}'' -> {2}")
  @MethodSource("levelNameCases")
  @DisplayName("levelToHtmlClass() returns the locale independent lowercase name, or the severity for unnamed levels " +
      "and names which are not valid class names")
  void levelName(String description, Level level, String expected, Locale defaultLocale)
  {
    Locale.setDefault(defaultLocale);

    assertEquals(expected, new LevelNameFormatter().levelToHtmlClass(level));
  }


  @Test
  @DisplayName("Formatted HTML contains CSS class level-info with the Turkish default locale")
  void formattedOutputWithTurkishLocale()
  {
    Locale.setDefault(TURKISH);

    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    protocol.info().message("message");

    final var output = protocol.format(new HtmlProtocolFormatter<>(new GuavaHtmlEncoder()), any());

    assertTrue(output.contains("class=\"level-info\""), output);
  }




  enum CustomLevel implements Level
  {
    VERBOSE;

    @Override
    public int severity() {
      return 50;
    }
  }




  record NamedLevel(@NotNull String name, int severity) implements Level
  {
    @Override
    public @NotNull String toString() {
      return name;
    }
  }




  /** Exposes the protected level conversion of the formatter. */
  private static final class LevelNameFormatter extends HtmlProtocolFormatter<String>
  {
    private LevelNameFormatter() {
      super(new GuavaHtmlEncoder());
    }


    @Override
    public @NotNull String levelToHtmlClass(@NotNull Level level) {
      return super.levelToHtmlClass(level);
    }
  }
}
