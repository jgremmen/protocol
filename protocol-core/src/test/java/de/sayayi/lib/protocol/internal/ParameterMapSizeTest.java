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
package de.sayayi.lib.protocol.internal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Map.Entry;
import java.util.Random;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static java.util.Spliterator.SIZED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests the size of the merged parameter view, which is cached until this map or one of its parents is modified, and
 * the storage growth for many parameters.
 * <p>
 * The fixture is a chain of 3 maps:
 * <pre>
 *   grandparent: a=1, b=2
 *   └── parent:  b=20, c=3
 *       └── child: c=30, d=4
 * </pre>
 * The merged view of the child therefore contains {@code a, b, c, d}.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Parameter map size")
class ParameterMapSizeTest
{
  static Stream<Arguments> modifications()
  {
    return Stream.of(
        modification("no modification", 4, chain -> {}),
        modification("new parameter in the child", 5, chain -> chain.child.put("e", 5)),
        modification("new parameter in the parent", 5, chain -> chain.parent.put("e", 5)),
        modification("new parameter in the grandparent", 5, chain -> chain.grandparent.put("e", 5)),
        modification("child shadows a parameter of the grandparent", 4, chain -> chain.child.put("a", 10)),
        modification("parent adds a parameter shadowed by the child", 4, chain -> chain.parent.put("d", 40)),
        modification("new value of an existing child parameter", 4, chain -> chain.child.put("d", 400)),
        modification("new value of an existing grandparent parameter", 4, chain -> chain.grandparent.put("a", 100)),
        modification("new parameters in all maps", 7, chain -> {
          chain.grandparent.put("x", 1);
          chain.parent.put("y", 2);
          chain.child.put("z", 3);
        })
    );
  }


  private static Arguments modification(String description, int expectedSize, Consumer<Chain> modification) {
    return arguments(description, expectedSize, modification);
  }


  @ParameterizedTest(name = "{0} -> size {1}")
  @MethodSource("modifications")
  @DisplayName("The merged size reflects modifications made after the size was calculated")
  void sizeAfterModification(String description, int expectedSize, Consumer<Chain> modification)
  {
    final var chain = new Chain();

    assertEquals(4, chain.child.size());

    modification.accept(chain);

    assertEquals(expectedSize, chain.child.size());
    assertEquals(countEntries(chain.child), chain.child.size());
    assertEquals(expectedSize, chain.child.unmodifiableMap().size());
  }


  @Test
  @DisplayName("The spliterator reports the merged size")
  void spliteratorSize()
  {
    final var chain = new Chain();
    chain.grandparent.put("e", 5);

    final var spliterator = chain.child.spliterator();

    assertTrue(spliterator.hasCharacteristics(SIZED));
    assertEquals(5, spliterator.estimateSize());
    assertEquals(5, chain.child.stream().count());
  }


  @Test
  @DisplayName("Many parameters inserted in random order are stored sorted")
  void manyParameters()
  {
    final var keys = new ArrayList<String>();
    IntStream.range(0, 1000).forEach(n -> keys.add(String.format("p%04d", n)));

    final var shuffledKeys = new ArrayList<>(keys);
    Collections.shuffle(shuffledKeys, new Random(42));

    final var map = new ParameterMap();
    shuffledKeys.forEach(key -> map.put(key, key));

    assertEquals(1000, map.size());
    assertEquals(keys, map.stream().map(Entry::getKey).toList());
    keys.forEach(key -> assertEquals(key, map.get(key)));
  }


  private static int countEntries(ParameterMap map)
  {
    var n = 0;

    for(var ignored: map)
      n++;

    return n;
  }




  static final class Chain
  {
    final ParameterMap grandparent = new ParameterMap();
    final ParameterMap parent = new ParameterMap(grandparent);
    final ParameterMap child = new ParameterMap(parent);


    Chain()
    {
      grandparent.put("a", 1);
      grandparent.put("b", 2);
      parent.put("b", 20);
      parent.put("c", 3);
      child.put("c", 30);
      child.put("d", 4);
    }
  }
}
