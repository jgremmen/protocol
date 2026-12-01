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

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.*;
import java.util.Map.Entry;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static java.lang.Math.max;
import static java.lang.System.arraycopy;
import static java.util.Arrays.copyOf;
import static java.util.Collections.emptyIterator;
import static java.util.Objects.requireNonNull;
import static java.util.Spliterator.DISTINCT;
import static java.util.Spliterator.NONNULL;
import static java.util.Spliterator.ORDERED;
import static java.util.Spliterator.SORTED;


/**
 * Lightweight parameter map optimized for protocol message parameters.
 * <p>
 * The map stores parameter names in sorted order and supports optional parent chaining. Lookups first inspect the
 * current map and then continue with the parent map, while iteration returns a merged view where entries in this map
 * override equally named entries from the parent.
 * <p>
 * This type is mutable and not thread-safe.
 *
 * @author Jeroen Gremmen
 * @since 1.0.0  (refactored in 1.6.0)
 */
public final class ParameterMap implements Iterable<Entry<String,Object>>
{
  /** Parent map whose parameters are inherited, or {@code null} if this map has no parent. */
  private final ParameterMap parent;

  /** Local entries sorted by parameter name, or {@code null} if no entry has been added yet. */
  private ParameterEntry[] entries;

  /** Number of local entries. */
  private int size;

  /** Number of modifications of the local entries, including replaced values. */
  private int modCount;

  /** Cached size of the merged view, or {@code -1} if not calculated yet. */
  private int mergedSize = -1;

  /** Modification count of this map and its parents at the time {@link #mergedSize} was calculated. */
  private long mergedSizeModCount;


  /**
   * Creates an empty parameter map without a parent.
   */
  public ParameterMap() {
    this(null);
  }


  /**
   * Creates an empty parameter map with an optional parent map.
   *
   * @param parent  parent parameter map or {@code null}
   */
  public ParameterMap(@Nullable ParameterMap parent)
  {
    this.parent = parent;

    entries = null;
    size = 0;
    modCount = 0;
  }


  /**
   * Adds or replaces a parameter value in this map.
   * <p>
   * If the parameter exists in this map, only the local value is updated.
   * Parent entries are not modified.
   *
   * @param parameter  parameter name, not {@code null} or empty
   * @param value      parameter value, may be {@code null}
   *
   * @throws NullPointerException      if {@code parameter} is {@code null}
   * @throws IllegalArgumentException  if {@code parameter} is empty
   */
  @Contract(mutates = "this")
  public void put(@NotNull String parameter, Object value)
  {
    if (requireNonNull(parameter, "parameter must not be null").isEmpty())
      throw new IllegalArgumentException("parameter must not be empty");

    if (size == 0)
      entries = new ParameterEntry[] { new ParameterEntry(parameter, value), null };
    else
    {
      int low = 0;
      int high = size - 1;

      while(low <= high)
      {
        final int mid = (low + high) >>> 1;
        final var entry = entries[mid];
        final int cmp = entry.key.compareTo(parameter);

        if (cmp < 0)
          low = mid + 1;
        else if (cmp > 0)
          high = mid - 1;
        else
        {
          if (!Objects.equals(entry.value, value))
          {
            modCount++;
            entry.value = value;
          }

          return;
        }
      }

      if (entries.length == size)
        entries = copyOf(entries, size + max(size >> 1, 2));

      arraycopy(entries, low, entries, low + 1, size - low);
      entries[low] = new ParameterEntry(parameter, value);
    }

    size++;
    modCount++;
  }


  /**
   * Checks whether a parameter is present in this map or any parent map.
   *
   * @param parameter  parameter name, not {@code null}
   *
   * @return  {@code true} if the parameter exists, {@code false} otherwise
   */
  @Contract(pure = true)
  public boolean has(@NotNull String parameter) {
    return getEntry(requireNonNull(parameter, "parameter must not be null")) != null;
  }


  /**
   * Returns a parameter value from this map or any parent map.
   *
   * @param parameter  parameter name, not {@code null}
   *
   * @return  parameter value, or {@code null} if the parameter is not present
   */
  @Contract(pure = true)
  public Object get(@NotNull String parameter)
  {
    final var entry = getEntry(requireNonNull(parameter, "parameter must not be null"));

    return entry == null ? null : entry.value;
  }


  /**
   * Returns an iterator over merged parameters from this map and its parent chain.
   * <p>
   * Parameters are ordered by key and local entries override parent entries with the same key.
   *
   * @return  iterator over parameter entries, never {@code null}
   */
  @Contract(value = "-> new", pure = true)
  public @NotNull Iterator<Entry<String,Object>> iterator() {
    return new ParameterIterator();
  }


  /**
   * Returns a spliterator for the merged parameter entries.
   *
   * @return  spliterator over parameter entries, never {@code null}
   */
  @Override
  public @NotNull Spliterator<Entry<String,Object>> spliterator() {
    return Spliterators.spliterator(iterator(), size(), ORDERED | SORTED | DISTINCT | NONNULL);
  }


  /**
   * Returns a sequential stream over the merged parameter entries.
   *
   * @return  stream of parameter entries, never {@code null}
   */
  @Contract(value = "-> new", pure = true)
  public @NotNull Stream<Entry<String,Object>> stream() {
    return StreamSupport.stream(spliterator(), false);
  }


  /**
   * Resolves a parameter entry from this map or any parent map.
   *
   * @param parameter  parameter name, not {@code null}
   *
   * @return  matching entry or {@code null}
   */
  @Contract(pure = true)
  private ParameterEntry getEntry(@NotNull String parameter)
  {
    for(int low = 0, high = size - 1; low <= high;)
    {
      final int mid = (low + high) >>> 1;
      final var entry = entries[mid];
      final int cmp = entry.key.compareTo(parameter);

      if (cmp < 0)
        low = mid + 1;
      else if (cmp > 0)
        high = mid - 1;
      else
        return entry;
    }

    return parent == null ? null : parent.getEntry(parameter);
  }


  /**
   * Returns the number of visible parameters in the merged view.
   * <p>
   * Parameters shadowed by local entries are counted once.
   *
   * @return  number of merged parameters
   */
  @Contract(pure = true)
  public int size()
  {
    if (parent == null)
      return size;

    // the merged size only changes if this map or one of its parents is modified
    final var chainModCount = chainModCount();

    if (mergedSize < 0 || mergedSizeModCount != chainModCount)
    {
      var n = 0;

      for(var iterator = iterator(); iterator.hasNext(); iterator.next())
        n++;

      mergedSize = n;
      mergedSizeModCount = chainModCount;
    }

    return mergedSize;
  }


  /**
   * Returns the sum of the modification counts of this map and its parents. As modification counts only increase, the
   * sum changes whenever one of the maps is modified.
   *
   * @return  sum of the modification counts of this map and its parents
   */
  @Contract(pure = true)
  private long chainModCount() {
    return modCount + (parent == null ? 0 : parent.chainModCount());
  }


  /**
   * Checks whether this map and its parent chain contain no parameters.
   *
   * @return  {@code true} if there are no visible parameters, {@code false} otherwise
   */
  @Contract(pure = true)
  public boolean isEmpty() {
    return size == 0 && (parent == null || parent.isEmpty());
  }


  /**
   * Returns an unmodifiable {@link Map} view of the merged parameters.
   * <p>
   * The view reflects later changes of this map and its parents. It fully adheres to the {@link Map} contract,
   * including {@link Map#equals(Object) equals} and {@link Map#hashCode() hashCode}, so it compares equal to any other
   * map with the same mappings. All modifying operations, including those of its collection views, throw an
   * {@link UnsupportedOperationException}.
   *
   * @return  unmodifiable map view, never {@code null}
   *
   * @since 1.7.0
   */
  @Contract(value = "-> new", pure = true)
  @UnmodifiableView
  public @NotNull Map<String,Object> unmodifiableMap() {
    return Collections.unmodifiableMap(new MapView(this));
  }


  /**
   * Returns an unmodifiable {@link Map} view of the merged parameters.
   *
   * @return  unmodifiable map view, never {@code null}
   *
   * @deprecated  misspelled, use {@link #unmodifiableMap()} instead
   */
  @Deprecated(since = "1.7.0")
  @Contract(value = "-> new", pure = true)
  @UnmodifiableView
  public @NotNull Map<String,Object> unmodifyableMap() {
    return unmodifiableMap();
  }


  /**
   * Returns a string representation of the merged parameters.
   *
   * @return  string representation in bracket notation
   */
  @Override
  public String toString()
  {
    var iterator = iterator();
    if (!iterator.hasNext())
      return "[]";

    final var s = new StringJoiner(",", "[", "]");

    iterator.forEachRemaining(e -> s.add(e.toString()));

    return s.toString();
  }




  /**
   * Read-only {@link Map} view backed by a {@link ParameterMap}.
   * <p>
   * {@link AbstractMap} provides {@code equals}, {@code hashCode}, {@code keySet} and {@code values} according to the
   * {@link Map} contract, based on {@link #entrySet()}. Modifications are rejected by the unmodifiable wrapper returned
   * by {@link ParameterMap#unmodifiableMap()}.
   */
  private static final class MapView extends AbstractMap<String,Object>
  {
    /** Parameter map backing this view. */
    private final @NotNull ParameterMap map;

    /** Entry set view, created on first access. */
    private Set<Entry<String,Object>> entrySet;


    /**
     * Creates a new map view.
     *
     * @param map  backing parameter map, not {@code null}
     */
    private MapView(@NotNull ParameterMap map) {
      this.map = map;
    }


    /** {@inheritDoc} */
    @Override
    public int size() {
      return map.size();
    }


    /** {@inheritDoc} */
    @Override
    public boolean isEmpty() {
      return map.isEmpty();
    }


    /** {@inheritDoc} */
    @Override
    public boolean containsKey(Object key) {
      return key instanceof String parameter && map.has(parameter);
    }


    /** {@inheritDoc} */
    @Override
    public Object get(Object key) {
      return key instanceof String parameter ? map.get(parameter) : null;
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull Set<Entry<String,Object>> entrySet()
    {
      if (entrySet == null)
      {
        entrySet = new AbstractSet<>() {
          @Override
          public @NotNull Iterator<Entry<String,Object>> iterator() {
            return map.iterator();
          }


          @Override
          public int size() {
            return map.size();
          }


          @Override
          public boolean isEmpty() {
            return map.isEmpty();
          }


          @Override
          public boolean contains(Object o)
          {
            return o instanceof Entry<?,?> entry &&
                   entry.getKey() instanceof String parameter &&
                   map.has(parameter) &&
                   Objects.equals(map.get(parameter), entry.getValue());
          }
        };
      }

      return entrySet;
    }
  }




  /**
   * Key-value entry used internally by {@link ParameterMap}. The value is replaced in place by
   * {@link ParameterMap#put(String, Object)}; {@link #setValue(Object)} is not supported.
   */
  private static final class ParameterEntry implements Entry<String,Object>
  {
    /** Parameter name. */
    private final @NotNull String key;

    /** Parameter value, may be {@code null}. */
    private Object value;


    /**
     * Creates a new parameter entry.
     *
     * @param key    parameter key, not {@code null}
     * @param value  parameter value
     */
    private ParameterEntry(@NotNull String key, Object value)
    {
      this.key = key;
      this.value = value;
    }


    /** {@inheritDoc} */
    @Contract(pure = true)
    public @NotNull String getKey() {
      return key;
    }


    /** {@inheritDoc} */
    @Contract(pure = true)
    public Object getValue() {
      return value;
    }


    /**
     * Unsupported operation.
     *
     * @throws UnsupportedOperationException always
     */
    @Override
    public Object setValue(Object value) {
      throw new UnsupportedOperationException("setValue");
    }


    /**
     * {@inheritDoc}
     * <p>
     * As defined by {@link Entry#equals(Object)}, this entry equals any map entry with the same key and value.
     */
    @Override
    public boolean equals(Object o)
    {
      return this == o || o instanceof Entry<?,?> that &&
             key.equals(that.getKey()) &&
             Objects.equals(value, that.getValue());
    }


    /**
     * {@inheritDoc}
     * <p>
     * As defined by {@link Entry#hashCode()}, the hash code combines the hash codes of key and value.
     */
    @Override
    public int hashCode() {
      return key.hashCode() ^ Objects.hashCode(value);
    }


    /** {@inheritDoc} */
    @Override
    public String toString() {
      return key + '=' + value;
    }
  }




  /**
   * Iterator over the merged parameter view of this map and its parent chain.
   * <p>
   * The iterator is fail-fast with respect to modifications of this map and its parents, including replaced values.
   */
  private final class ParameterIterator implements Iterator<Entry<String,Object>>
  {
    /** Iterator over the merged entries of the parent map. */
    private final @NotNull Iterator<Entry<String,Object>> parentIterator;

    /** Modification count of this map when the iteration started. */
    private final int expectedModCount;

    /** Next parent entry not yet returned, or {@code null} if it has not been fetched or is overridden. */
    private Entry<String,Object> nextParentEntry;

    /** Entry returned by the next call to {@link #next()}, or {@code null} if the iteration is complete. */
    private Entry<String,Object> nextEntry;

    /** Index of the next local entry to be merged. */
    private int n = 0;


    /**
     * Creates a new iterator.
     */
    private ParameterIterator()
    {
      parentIterator = parent == null ? emptyIterator() : parent.iterator();
      expectedModCount = modCount;
      nextParentEntry = null;

      prepareNext();
    }


    /**
     * Advances the iterator to the next merged entry.
     */
    private void prepareNext()
    {
      nextEntry = null;

      if (nextParentEntry == null && parentIterator.hasNext())
        nextParentEntry = parentIterator.next();

      if (n >= size)
      {
        nextEntry = nextParentEntry;
        nextParentEntry = null;
      }
      else
      {
        final var entry = entries[n];
        var cmp = 1;

        if (nextParentEntry != null && (cmp = nextParentEntry.getKey().compareTo(entry.key)) < 0)
        {
          nextEntry = nextParentEntry;
          nextParentEntry = null;
        }
        else
        {
          nextEntry = entry;
          n++;

          if (cmp == 0)
            nextParentEntry = null;
        }
      }
    }


    /** {@inheritDoc} */
    @Override
    public boolean hasNext() {
      return nextEntry != null;
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull Entry<String,Object> next()
    {
      if (expectedModCount != modCount)
        throw new ConcurrentModificationException();

      if (nextEntry == null)
        throw new NoSuchElementException();

      final var next = nextEntry;

      prepareNext();

      return next;
    }
  }
}
