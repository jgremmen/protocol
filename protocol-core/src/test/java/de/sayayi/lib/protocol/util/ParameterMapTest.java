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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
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
 * Tests {@link de.sayayi.lib.protocol.util.ParameterMap ParameterMap}: lookup in a map and its parents, adding and
 * replacing parameters, merged iteration in key order, the unmodifiable map view and fail-fast iteration.
 *
 * @author Jeroen Gremmen
 * @since 1.0.0
 */
@DisplayName("ParameterMap")
class ParameterMapTest
{
  /** Map without parent: {@code a = a1, c = c1, e = e1}. */
  private ParameterMap flat;

  /** Empty root map of the chain. */
  private ParameterMap root;

  /** Parent map of the chain: {@code a = a1, d = d1, g = g1}. */
  private ParameterMap parent;

  /** Child map of the chain: {@code b = b2, d = d2, f = f2, h = h2}. */
  private ParameterMap child;


  @BeforeEach
  void createMaps()
  {
    flat = new ParameterMap();
    flat.put("c", "c1");
    flat.put("e", "e1");
    flat.put("a", "a1");

    root = new ParameterMap();

    parent = new ParameterMap(root);
    parent.put("a", "a1");
    parent.put("d", "d1");
    parent.put("g", "g1");

    child = new ParameterMap(parent);
    child.put("b", "b2");
    child.put("d", "d2");
    child.put("f", "f2");
    child.put("h", "h2");
  }


  static Stream<Arguments> flatLookupCases()
  {
    return Stream.of(
        arguments("a", "a1"),
        arguments("c", "c1"),
        arguments("e", "e1"),
        arguments("b", null),
        arguments("d", null));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("flatLookupCases")
  @DisplayName("get() and has() look up parameters in a map without parent")
  void lookupWithoutParent(String key, Object expected)
  {
    assertEquals(expected, flat.get(key));
    assertEquals(expected != null, flat.has(key));
  }


  static Stream<Arguments> chainedLookupCases()
  {
    return Stream.of(
        arguments("a", "a1"),
        arguments("b", "b2"),
        arguments("d", "d2"),
        arguments("f", "f2"),
        arguments("g", "g1"),
        arguments("h", "h2"),
        arguments("c", null));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("chainedLookupCases")
  @DisplayName("get(), has() and the unmodifiable map look up parameters in the map and its parents")
  void lookupWithParents(String key, Object expected)
  {
    final var unmodifiableMap = child.unmodifiableMap();

    assertEquals(expected, child.get(key));
    assertEquals(expected != null, child.has(key));
    assertEquals(expected, unmodifiableMap.get(key));
    assertEquals(expected != null, unmodifiableMap.containsKey(key));
  }


  @Test
  @DisplayName("Adding a new parameter increases the size; putting an existing one replaces its value")
  void putWithoutParent()
  {
    assertEquals(3, flat.size());

    flat.put("b", "b1");
    assertEquals(4, flat.size());

    flat.put("e", "e2");
    assertEquals(4, flat.size());
    assertEquals("e2", flat.get("e"));
  }


  @Test
  @DisplayName("Iterating a map merges its parameters with those of its parents in key order")
  void iterateWithParents()
  {
    final var values = new ArrayList<Object>();
    child.iterator().forEachRemaining(parameter -> values.add(parameter.getValue()));

    assertEquals(List.of("a1", "b2", "d2", "f2", "g1", "h2"), values);

    assertTrue(root.isEmpty());
    assertFalse(parent.isEmpty());
    assertFalse(child.isEmpty());
  }


  @Test
  @DisplayName("The unmodifiable map shows the merged parameters of the map and its parents")
  void unmodifiableMap()
  {
    final var um = child.unmodifiableMap();
    final var expectedKeys = new HashSet<>(List.of("a", "b", "d", "f", "g", "h"));
    final var expectedMap = Map.of("a", "a1", "b", "b2", "d", "d2", "f", "f2", "g", "g1", "h", "h2");

    assertFalse(um.isEmpty());
    assertEquals(6, um.size());
    assertTrue(um.containsValue("f2"));
    assertFalse(um.containsValue("d1"));
    assertEquals(expectedKeys, um.keySet());
    assertEquals(um.keySet(), expectedKeys);
    assertEquals(expectedMap, um);
    assertEquals(um, expectedMap);
    assertArrayEquals(new Object[] { "a", "b", "d", "f", "g", "h" }, um.keySet().toArray());
    assertArrayEquals(new String[] { "a", "b", "d", "f", "g", "h" }, um.keySet().toArray(new String[0]));
  }


  @Test
  @SuppressWarnings("deprecation")
  @DisplayName("The deprecated unmodifyableMap() returns the same view as unmodifiableMap()")
  void deprecatedUnmodifyableMap() {
    assertEquals(child.unmodifiableMap(), child.unmodifyableMap());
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
    final var iterator = child.iterator();
    assertEquals("a", iterator.next().getKey());

    modification.accept(parent, child);

    assertThrows(ConcurrentModificationException.class, () -> {
      while(iterator.hasNext())
        iterator.next();
    });
  }
}
