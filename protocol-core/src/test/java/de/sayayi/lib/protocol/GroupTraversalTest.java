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
package de.sayayi.lib.protocol;

import de.sayayi.lib.protocol.ProtocolEntry.Message;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.function.ToIntFunction;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that querying a group evaluates the matcher at most once per message, regardless of the nesting depth and the
 * visibility of the nested groups.
 * <p>
 * The fixture is a chain of nested groups, each with a header and 2 messages:
 * <pre>
 *   root
 *   └── group (visibility under test)
 *       ├── message, message
 *       └── group (visibility under test)
 *           ├── message, message
 *           └── ... ({@value #DEPTH} levels)
 * </pre>
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Group traversal")
class GroupTraversalTest
{
  private static final int DEPTH = 8;
  private static final int MESSAGES_PER_GROUP = 2;


  static Stream<Arguments> queries()
  {
    return Stream.of(Visibility.values()).flatMap(visibility -> Stream.of(
        arguments(visibility, "getVisibleEntryCount",
            (ToIntFunction<CountingQuery>)q -> q.group.getVisibleEntryCount(q.matcher)),
        arguments(visibility, "getHeaderLevel",
            (ToIntFunction<CountingQuery>)q -> ((ProtocolEntry.Group<String>)q.group).getHeaderLevel(q.matcher).severity()),
        arguments(visibility, "isHeaderVisible",
            (ToIntFunction<CountingQuery>)q -> q.group.isHeaderVisible(q.matcher) ? 1 : 0)
    ));
  }


  @ParameterizedTest(name = "{1}() with nested {0} groups")
  @MethodSource("queries")
  @DisplayName("A group query evaluates the matcher at most once per message")
  void matcherEvaluatedOncePerMessage(Visibility visibility, String query, ToIntFunction<CountingQuery> function)
  {
    final var countingQuery = new CountingQuery(visibility);

    function.applyAsInt(countingQuery);

    final var messageCount = DEPTH * MESSAGES_PER_GROUP;
    assertTrue(countingQuery.matcher.calls <= messageCount,
        query + "() evaluated the matcher " + countingQuery.matcher.calls + " times for " + messageCount + " messages");
  }




  static final class CountingQuery
  {
    final ProtocolGroup<String> group;
    final CountingMatcher matcher = new CountingMatcher();


    CountingQuery(@NotNull Visibility visibility)
    {
      final var root = StringProtocolFactory.createPlainTextFactory().createProtocol();
      group = root.createGroup();
      ProtocolGroup<String> current = group;

      for(int depth = 1; depth <= DEPTH; depth++)
      {
        current.setVisibility(visibility).setGroupMessage("group " + depth);
        for(int n = 1; n <= MESSAGES_PER_GROUP; n++)
          current.info().message("message " + depth + '.' + n);

        if (depth < DEPTH)
          current = current.createGroup();
      }
    }
  }




  static final class CountingMatcher implements MessageMatcher
  {
    int calls;


    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message)
    {
      calls++;
      return true;
    }
  }
}
