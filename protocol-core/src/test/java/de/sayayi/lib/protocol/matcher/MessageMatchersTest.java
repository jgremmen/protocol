/*
 * Copyright 2021 Jeroen Gremmen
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
package de.sayayi.lib.protocol.matcher;

import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.ProtocolFactory.DEFAULT_TAG_NAME;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasAllOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasAnyOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasMessage;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasNoneOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasParam;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasParamValue;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the tag, parameter and message id matchers against a protocol containing a single message.
 *
 * @author Jeroen Gremmen
 */
@DisplayName("Tag, parameter and message id matchers")
class MessageMatchersTest
{
  /** Message with tags {@code default} and {@code gui}. */
  private static final Consumer<Protocol<String>> TAGGED_MESSAGE =
      protocol -> protocol.debug().forTag("gui").message("Test");

  /** Message with parameters {@code id = 34}, {@code null = null} and {@code not-null = true}. */
  private static final Consumer<Protocol<String>> MESSAGE_WITH_PARAMETERS =
      protocol -> protocol.info().message("Test").with("id", 34).with("null", null).with("not-null", true);

  /** Message with id {@code MSG-0341}. */
  private static final Consumer<Protocol<String>> MESSAGE_WITH_ID = protocol -> protocol.info().message("MSG-0341");


  static Stream<Arguments> matchers()
  {
    return Stream.of(
        arguments("has-tag(gui)", TAGGED_MESSAGE, hasTag("gui"), true),
        arguments("has-tag(default)", TAGGED_MESSAGE, hasTag(DEFAULT_TAG_NAME), true),
        arguments("has-tag(support)", TAGGED_MESSAGE, hasTag("support"), false),
        arguments("has-tag('')", TAGGED_MESSAGE, hasTag(""), false),

        arguments("any-of(support, gui, xyz)", TAGGED_MESSAGE, hasAnyOf("support", "gui", "xyz"), true),
        arguments("any-of(default)", TAGGED_MESSAGE, hasAnyOf(DEFAULT_TAG_NAME), true),
        arguments("any-of(support, xyz)", TAGGED_MESSAGE, hasAnyOf("support", "xyz"), false),

        arguments("all-of(default, gui)", TAGGED_MESSAGE, hasAllOf(DEFAULT_TAG_NAME, "gui"), true),
        arguments("all-of(default)", TAGGED_MESSAGE, hasAllOf(DEFAULT_TAG_NAME), true),
        arguments("all-of(support, gui)", TAGGED_MESSAGE, hasAllOf("support", "gui"), false),

        arguments("none-of(support, xyz)", TAGGED_MESSAGE, hasNoneOf("support", "xyz"), true),
        arguments("none-of(support, gui)", TAGGED_MESSAGE, hasNoneOf("support", "gui"), false),
        arguments("none-of(default, gui)", TAGGED_MESSAGE, hasNoneOf(DEFAULT_TAG_NAME, "gui"), false),

        arguments("has-param(id)", MESSAGE_WITH_PARAMETERS, hasParam("id"), true),
        arguments("has-param('')", MESSAGE_WITH_PARAMETERS, hasParam(""), false),
        arguments("has-param(test)", MESSAGE_WITH_PARAMETERS, hasParam("test"), false),

        arguments("has-param-value(null)", MESSAGE_WITH_PARAMETERS, hasParamValue("null"), false),
        arguments("has-param-value(not-null)", MESSAGE_WITH_PARAMETERS, hasParamValue("not-null"), true),
        arguments("has-param-value(null, null)", MESSAGE_WITH_PARAMETERS, hasParamValue("null", null), true),
        arguments("has-param-value(not-null, true)", MESSAGE_WITH_PARAMETERS, hasParamValue("not-null", true), true),
        arguments("has-param-value(not-null, 'true')", MESSAGE_WITH_PARAMETERS,
            hasParamValue("not-null", "true"), false),

        arguments("message(MSG-0341)", MESSAGE_WITH_ID, hasMessage("MSG-0341"), true),
        arguments("message(MSG-0001)", MESSAGE_WITH_ID, hasMessage("MSG-0001"), false),
        arguments("message('')", MESSAGE_WITH_ID, hasMessage(""), false)
    );
  }

  @ParameterizedTest(name = "{0} -> {3}")
  @MethodSource("matchers")
  @DisplayName("The matcher accepts or rejects the message")
  void matches(String description, Consumer<Protocol<String>> message, MessageMatcher matcher, boolean expected) {
    assertEquals(expected, protocolWith(message).matches(matcher));
  }


  private static @NotNull Protocol<String> protocolWith(@NotNull Consumer<Protocol<String>> message)
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    message.accept(protocol);

    return protocol;
  }
}
