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
package de.sayayi.lib.protocol.matcher;

import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.between;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.inGroup;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.inProtocol;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.inRoot;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests which messages of a protocol structure are selected by the level range, location and negation matchers.
 * <p>
 * The protocol structure used by all tests:
 * <pre>
 *   root:    r-debug, r-info, r-warn, r-error
 *   group g: g-info
 *     group sub (in g): sub-warn
 *   group limited (level limit INFO): limited-error
 * </pre>
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Level range, location and negation matchers")
class LocationAndRangeMatcherTest
{
  private static final Set<String> ROOT_MESSAGES = Set.of("r-debug", "r-info", "r-warn", "r-error");
  private static final Set<String> GROUP_MESSAGES = Set.of("g-info", "sub-warn", "limited-error");

  private static Protocol<String> protocol;
  private static ProtocolGroup<String> groupG;
  private static ProtocolGroup<String> groupSub;


  @BeforeAll
  static void createProtocol()
  {
    protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();

    protocol
        .debug().message("r-debug")
        .info().message("r-info")
        .warn().message("r-warn")
        .error().message("r-error");

    groupG = protocol.createGroup("g");
    groupG.info().message("g-info");

    groupSub = groupG.createGroup("sub");
    groupSub.warn().message("sub-warn");

    protocol.createGroup("limited").setLevelLimit(INFO).error().message("limited-error");
  }


  static Stream<Arguments> matchers()
  {
    return Stream.of(
        arguments("between(info, warn)", (Supplier<MessageMatcher>)() -> between(INFO, WARN),
            Set.of("r-info", "r-warn", "g-info", "sub-warn", "limited-error")),
        arguments("between(debug, debug)", (Supplier<MessageMatcher>)() -> between(DEBUG, DEBUG),
            Set.of("r-debug")),
        arguments("between(error, highest)", (Supplier<MessageMatcher>)() -> between(ERROR, HIGHEST),
            Set.of("r-error")),
        arguments("between(warn, error)", (Supplier<MessageMatcher>)() -> between(WARN, ERROR),
            Set.of("r-warn", "r-error", "sub-warn")),
        arguments("in-group", (Supplier<MessageMatcher>)MessageMatchers::inGroup,
            GROUP_MESSAGES),
        arguments("in-group('')", (Supplier<MessageMatcher>)() -> inGroup(""),
            GROUP_MESSAGES),
        arguments("in-group('g')", (Supplier<MessageMatcher>)() -> inGroup("g"),
            Set.of("g-info")),
        arguments("in-group('sub')", (Supplier<MessageMatcher>)() -> inGroup("sub"),
            Set.of("sub-warn")),
        arguments("in-group('unknown')", (Supplier<MessageMatcher>)() -> inGroup("unknown"),
            Set.of()),
        arguments("in-root", (Supplier<MessageMatcher>)MessageMatchers::inRoot,
            ROOT_MESSAGES),
        arguments("in-protocol(root)", (Supplier<MessageMatcher>)() -> inProtocol(protocol),
            ROOT_MESSAGES),
        arguments("in-protocol(g)", (Supplier<MessageMatcher>)() -> inProtocol(groupG),
            Set.of("g-info")),
        arguments("in-protocol(sub)", (Supplier<MessageMatcher>)() -> inProtocol(groupSub),
            Set.of("sub-warn")),
        arguments("in-protocol(other protocol)", (Supplier<MessageMatcher>)() ->
                inProtocol(StringProtocolFactory.createPlainTextFactory().createProtocol()),
            Set.of()),
        arguments("not(in-group)", (Supplier<MessageMatcher>)() -> not(inGroup()),
            ROOT_MESSAGES),
        arguments("not(in-root)", (Supplier<MessageMatcher>)() -> not(inRoot()),
            GROUP_MESSAGES),
        arguments("not(between(info, warn))", (Supplier<MessageMatcher>)() -> not(between(INFO, WARN)),
            Set.of("r-debug", "r-error")),
        arguments("not(in-group('g'))", (Supplier<MessageMatcher>)() -> not(inGroup("g")),
            Set.of("r-debug", "r-info", "r-warn", "r-error", "sub-warn", "limited-error"))
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("matchers")
  @DisplayName("The matcher selects exactly the expected messages, with levels capped by the group level limit")
  void matchedMessages(String description, Supplier<MessageMatcher> matcher, Set<String> expectedMessages) {
    assertEquals(new TreeSet<>(expectedMessages), matchedMessages(matcher.get()));
  }


  private static @NotNull Set<String> matchedMessages(@NotNull MessageMatcher matcher)
  {
    final var messages = new TreeSet<String>();

    protocol.iterator(matcher).forEachRemaining(entry -> {
      if (entry instanceof MessageEntry<String> message && !message.isGroupMessage())
        messages.add(message.getMessage());
    });

    return messages;
  }
}
