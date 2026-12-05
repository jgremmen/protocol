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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;


/**
 * Tests that {@link ParameterMap#unmodifiableMap()} and its collection views adhere to the {@link Map}, {@link Set},
 * {@link java.util.Collection} and {@link Map.Entry} contracts.
 * <p>
 * The fixture is a parameter map with a parent, where the child overrides one parent parameter and contains a parameter
 * with a {@code null} value:
 * <pre>
 *   parent:  a=1, d=parent-d
 *   child:   b=2, d=child-d, n=null
 *   merged:  a=1, b=2, d=child-d, n=null
 * </pre>
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("ParameterMap unmodifiable view")
class ParameterMapViewTest
{
  private Map<String,Object> view;
  private Map<String,Object> expected;


  @BeforeEach
  void createFixture()
  {
    final var parent = new ParameterMap();
    parent.put("a", 1);
    parent.put("d", "parent-d");

    final var child = new ParameterMap(parent);
    child.put("b", 2);
    child.put("d", "child-d");
    child.put("n", null);

    view = child.unmodifiableMap();

    expected = new HashMap<>();
    expected.put("a", 1);
    expected.put("b", 2);
    expected.put("d", "child-d");
    expected.put("n", null);
  }


  @Test
  @DisplayName("Map equals an equal HashMap in both directions and has the same hash code")
  void mapEqualsAndHashCode()
  {
    assertEquals(expected, view);
    assertEquals(view, expected);
    assertEquals(expected.hashCode(), view.hashCode());
  }


  @Test
  @DisplayName("Map does not equal a map with a different value")
  void mapNotEqualsDifferentValue()
  {
    expected.put("b", 3);

    assertNotEquals(expected, view);
    assertNotEquals(view, expected);
  }


  @Test
  @DisplayName("Map lookups see child values, inherited parent values and null values")
  void mapLookups()
  {
    assertEquals(4, view.size());
    assertEquals(1, view.get("a"));
    assertEquals("child-d", view.get("d"));
    assertTrue(view.containsKey("n"));
    assertNull(view.get("n"));
    assertFalse(view.containsKey("x"));
    assertTrue(view.containsValue(null));
    assertTrue(view.containsValue("child-d"));
    assertFalse(view.containsValue("parent-d"));
  }


  @Test
  @DisplayName("keySet() equals an equal Set in both directions, has the same hash code and sorted order")
  void keySetEqualsAndHashCode()
  {
    final var keys = Set.of("a", "b", "d", "n");

    assertEquals(keys, view.keySet());
    assertEquals(view.keySet(), keys);
    assertEquals(keys.hashCode(), view.keySet().hashCode());
    assertArrayEquals(new String[] { "a", "b", "d", "n" }, view.keySet().toArray(new String[0]));
  }


  @Test
  @DisplayName("entrySet() equals an equal entry set in both directions and has the same hash code")
  void entrySetEqualsAndHashCode()
  {
    assertEquals(expected.entrySet(), view.entrySet());
    assertEquals(view.entrySet(), expected.entrySet());
    assertEquals(expected.entrySet().hashCode(), view.entrySet().hashCode());
  }


  @Test
  @DisplayName("entrySet() contains entries of other Map.Entry implementations with the same key and value")
  void entrySetContainsForeignEntries()
  {
    assertTrue(view.entrySet().contains(Map.entry("a", 1)));
    assertTrue(view.entrySet().contains(new HashMap.SimpleEntry<>("n", null)));
    assertFalse(view.entrySet().contains(Map.entry("d", "parent-d")));
    assertFalse(view.entrySet().contains(Map.entry("x", 1)));
  }


  @Test
  @DisplayName("Entries equal other Map.Entry implementations with the same key and value and share their hash code")
  void entryEqualsAndHashCode()
  {
    for(var entry: view.entrySet())
    {
      final var other = new HashMap.SimpleEntry<>(entry.getKey(), entry.getValue());

      assertEquals(other, entry);
      assertEquals(entry, other);
      assertEquals(other.hashCode(), entry.hashCode());
    }
  }


  @Test
  @DisplayName("values() can be copied into arrays and collections in key order")
  void valuesToArray()
  {
    final var values = new Object[] { 1, 2, "child-d", null };

    assertArrayEquals(values, view.values().toArray());
    assertArrayEquals(values, view.values().toArray(new Object[0]));
    assertEquals(Arrays.asList(values), new ArrayList<>(view.values()));
  }


  @Test
  @DisplayName("The view reflects parameters added to the backing map after its creation")
  void viewReflectsLaterChanges()
  {
    final var map = new ParameterMap();
    final var liveView = map.unmodifiableMap();

    map.put("x", "1");

    assertEquals(Map.of("x", "1"), liveView);
  }


  @SuppressWarnings("RedundantCollectionOperation")
  static Stream<Arguments> modifyingOperations()
  {
    return Stream.of(
        operation("Map.put", m -> m.put("x", 1)),
        operation("Map.remove", m -> m.remove("a")),
        operation("Map.putAll", m -> m.putAll(Map.of("x", 1))),
        operation("Map.clear", Map::clear),
        operation("Map.computeIfAbsent", m -> m.computeIfAbsent("x", k -> 1)),
        operation("Map.replaceAll", m -> m.replaceAll((k, v) -> v)),
        operation("keySet().remove", m -> m.keySet().remove("a")),
        operation("keySet().removeIf", m -> m.keySet().removeIf(k -> false)),
        operation("keySet().clear", m -> m.keySet().clear()),
        operation("keySet().iterator().remove", m -> {
          final var iterator = m.keySet().iterator();
          iterator.next();
          iterator.remove();
        }),
        operation("values().remove", m -> m.values().remove(1)),
        operation("values().retainAll", m -> m.values().retainAll(List.of())),
        operation("entrySet().remove", m -> m.entrySet().remove(Map.entry("a", 1))),
        operation("entrySet().add", m -> m.entrySet().add(Map.entry("x", 1))),
        operation("Entry.setValue", m -> m.entrySet().iterator().next().setValue(5))
    );
  }

  @ParameterizedTest(name = "{0} is rejected")
  @MethodSource("modifyingOperations")
  @DisplayName("Modifying the view or its collection views throws UnsupportedOperationException")
  void modificationIsRejected(String operation, Consumer<Map<String,Object>> modification)
  {
    assertThrows(UnsupportedOperationException.class, () -> modification.accept(view));
    assertEquals(expected, view);
  }


  private static Arguments operation(String name, Consumer<Map<String,Object>> modification) {
    return arguments(name, modification);
  }
}
