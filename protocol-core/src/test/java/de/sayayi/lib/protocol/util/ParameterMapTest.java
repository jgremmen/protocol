/*
 * Copyright 2020 Jeroen Gremmen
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
package de.sayayi.lib.protocol.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ConcurrentModificationException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * @author Jeroen Gremmen
 */
@DisplayName("ParameterMap")
class ParameterMapTest
{
  @Test
  @DisplayName("Adding distinct parameters to a map without parent increases its size")
  void putWithoutParent()
  {
    final var map = new ParameterMap();

    map.put("c", "c");
    map.put("b", "b");
    map.put("e", "e");
    map.put("a", "a");

    assertEquals(4, map.size());
  }


  @Test
  @DisplayName("Parameter values can be looked up in a map without parent")
  void getWithoutParent()
  {
    final var map = new ParameterMap();

    map.put("c", "c1");
    map.put("e", "e1");
    map.put("a", "a1");

    assertEquals("a1", map.get("a"));
    assertEquals("c1", map.get("c"));
    assertEquals("e1", map.get("e"));
  }


  @Test
  @DisplayName("Putting an existing parameter replaces its value without changing the size")
  void replaceWithoutParent()
  {
    final var map = new ParameterMap();

    map.put("c", "c1");
    map.put("e", "e1");
    map.put("a", "a1");

    map.put("e", "e");

    assertEquals(3, map.size());
    assertEquals("e", map.get("e"));
  }


  @Test
  @DisplayName("has() tells whether a parameter exists in a map without parent")
  void hasWithoutParent()
  {
    final var map = new ParameterMap();

    map.put("c", "c");
    map.put("e", "e");
    map.put("a", "a");

    assertTrue(map.has("c"));
    assertTrue(map.has("e"));
    assertTrue(map.has("a"));

    assertFalse(map.has("d"));
  }


  @Test
  @DisplayName("Iterating a map merges its parameters with those of its parents in key order")
  void iterateWithParents()
  {
    final var map0 = new ParameterMap();

    final var map1 = new ParameterMap(map0);

    map1.put("a", "a1");
    map1.put("d", "d1");
    map1.put("g", "g1");

    final var map2 = new ParameterMap(map1);

    map2.put("b", "b2");
    map2.put("d", "d2");
    map2.put("f", "f2");
    map2.put("h", "h2");

    final var iterator = map2.iterator();

    assertEquals("a1", iterator.next().getValue());
    assertEquals("b2", iterator.next().getValue());
    assertEquals("d2", iterator.next().getValue());
    assertEquals("f2", iterator.next().getValue());
    assertEquals("g1", iterator.next().getValue());
    assertEquals("h2", iterator.next().getValue());

    assertTrue(map0.isEmpty());
    assertFalse(map1.isEmpty());
    assertFalse(map2.isEmpty());
  }


  @Test
  @DisplayName("The unmodifiable map shows the merged parameters of the map and its parent")
  void unmodifyableMap()
  {
    final var map1 = new ParameterMap();

    map1.put("a", "a1");
    map1.put("d", "d1");
    map1.put("g", "g1");

    final var map2 = new ParameterMap(map1);

    map2.put("b", "b2");
    map2.put("d", "d2");
    map2.put("f", "f2");
    map2.put("h", "h2");

    final var um = map2.unmodifyableMap();

    assertFalse(um.isEmpty());
    assertEquals(6, um.size());
    assertEquals("a1", um.get("a"));
    assertEquals("d2", um.get("d"));
    assertTrue(um.containsKey("h"));
    assertTrue(um.containsValue("f2"));
    assertEquals(new HashSet<>(List.of("a", "b", "d", "f", "g", "h")), um.keySet());
    assertEquals(um.keySet(), new HashSet<>(List.of("a", "b", "d", "f", "g", "h")));
    assertEquals(Map.of("a", "a1", "b", "b2", "d", "d2", "f", "f2", "g", "g1", "h", "h2"), um);
    assertEquals(um, Map.of("a", "a1", "b", "b2", "d", "d2", "f", "f2", "g", "g1", "h", "h2"));
    assertArrayEquals(new Object[] { "a", "b", "d", "f", "g", "h" }, um.keySet().toArray());
    assertArrayEquals(new String[] { "a", "b", "d", "f", "g", "h" }, um.keySet().toArray(new String[0]));
  }


  static Stream<Arguments> concurrentModifications()
  {
    return Stream.of(
        arguments("new parameter in the iterated map", (BiConsumer<ParameterMap,ParameterMap>)(p, c) -> c.put("x", 1)),
        arguments("new parameter in the parent map", (BiConsumer<ParameterMap,ParameterMap>)(p, c) -> p.put("x", 1))
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("concurrentModifications")
  @DisplayName("Iterating the map fails fast after a modification made during the iteration")
  void iteratorFailsFast(String description, BiConsumer<ParameterMap,ParameterMap> modification)
  {
    final var parent = new ParameterMap();
    parent.put("a", 1);
    parent.put("c", 3);
    parent.put("e", 5);

    final var child = new ParameterMap(parent);
    child.put("b", 2);
    child.put("d", 4);

    final var iterator = child.iterator();
    assertEquals("a", iterator.next().getKey());

    modification.accept(parent, child);

    assertThrows(ConcurrentModificationException.class, () -> {
      while(iterator.hasNext())
        iterator.next();
    });
  }
}
