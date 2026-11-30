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

import de.sayayi.lib.protocol.matcher.internal.Conjunction;
import de.sayayi.lib.protocol.matcher.internal.Disjunction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isInfo;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.none;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the simplifications applied when combining message matchers with {@code and}, {@code or} and {@code not}.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Junction simplification")
class JunctionSimplificationTest
{
  private static final MessageMatcher.Junction A = hasTag("a");
  private static final MessageMatcher.Junction B = hasTag("b");
  private static final MessageMatcher.Junction C = isInfo();


  static Stream<Arguments> simplifications()
  {
    return Stream.of(
        // conjunction
        arguments("any and a", any().and(A), A),
        arguments("a and any", A.and(any()), A),
        arguments("any and any", any().and(any()), any()),
        arguments("none and a", none().and(A), none()),
        arguments("a and none", A.and(none()), none()),
        arguments("a and a", A.and(A), A),
        arguments("(a and b) and c", A.and(B).and(C), Conjunction.of(A, B, C)),
        arguments("a and (b and c)", A.and(B.and(C)), Conjunction.of(A, B, C)),
        arguments("(a and b) and (b and a)", A.and(B).and(B.and(A)), Conjunction.of(A, B)),
        arguments("a and b equals b and a", A.and(B), B.and(A)),

        // disjunction
        arguments("none or a", none().or(A), A),
        arguments("a or none", A.or(none()), A),
        arguments("none or none", none().or(none()), none()),
        arguments("any or a", any().or(A), any()),
        arguments("a or any", A.or(any()), any()),
        arguments("a or a", A.or(A), A),
        arguments("(a or b) or c", A.or(B).or(C), Disjunction.of(A, B, C)),
        arguments("a or (b or c)", A.or(B.or(C)), Disjunction.of(A, B, C)),
        arguments("a or b equals b or a", A.or(B), B.or(A)),

        // mixed: a disjunction inside a conjunction is not flattened, and vice versa
        arguments("(a or b) and c", A.or(B).and(C), Conjunction.of(Disjunction.of(A, B), C)),
        arguments("(a and b) or c", A.and(B).or(C), Disjunction.of(Conjunction.of(A, B), C)),

        // negation
        arguments("not any", not(any()), none()),
        arguments("not none", not(none()), any()),
        arguments("not not a", not(not(A)), A),
        arguments("not not not a", not(not(not(A))), not(A))
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("simplifications")
  @DisplayName("Combined matchers are simplified to an equal, flattened matcher")
  void simplification(String description, MessageMatcher actual, MessageMatcher expected) {
    assertEquals(expected, actual);
  }
}
