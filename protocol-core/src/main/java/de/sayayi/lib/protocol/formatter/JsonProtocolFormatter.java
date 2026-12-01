/*
 * Copyright 2025 Jeroen Gremmen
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
package de.sayayi.lib.protocol.formatter;

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;
import de.sayayi.lib.protocol.ProtocolFormatter;
import de.sayayi.lib.protocol.ProtocolIterator.GroupEndEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import org.intellij.lang.annotations.Language;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.MustBeInvokedByOverriders;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static de.sayayi.lib.protocol.ProtocolFactory.DEFAULT_TAG_NAME;
import static java.time.Instant.ofEpochMilli;
import static java.util.Locale.ROOT;


/**
 * A {@link ProtocolFormatter} that renders the protocol as a JSON array of message objects. Each message object
 * contains properties like {@code level}, {@code message}, {@code group}, {@code creation-time}, {@code message-id} and
 * optionally {@code tags}. Group entries are nested objects with a {@code messages} array containing their child
 * messages.
 * <p>
 * The output can be pretty-printed with indentation or compact without whitespace, controlled via the constructor
 * parameter.
 * <p>
 * Subclasses can customize the generated JSON by overriding {@link #decorateMessageEntries},
 * {@link #decorateGroupEntries}, {@link #extractTagNames} and {@link #levelToString}.
 * <p>
 * Strings are escaped so that the output contains US-ASCII characters only. As {@code <}, {@code >} and {@code &} are
 * escaped as well, the output can be embedded in an HTML {@code <script>} element.
 * <p>
 * A formatter collects its output in internal state and is therefore not thread safe. It can be reused for another
 * protocol, as {@link #init(ProtocolFactory, MessageMatcher, int) init} resets that state.
 *
 * @param <M>  internal message object type
 *
 * @author Jeroen Gremmen
 * @since 1.6.1
 */
public class JsonProtocolFormatter<M> implements ProtocolFormatter<M,String>
{
  /** Tells whether a class provides its own {@code toString()} implementation instead of inheriting it from Object. */
  private static final ClassValue<Boolean> HAS_OWN_TO_STRING = new ClassValue<>() {
    @Override
    protected Boolean computeValue(@NotNull Class<?> type)
    {
      try {
        return type.getMethod("toString").getDeclaringClass() != Object.class;
      } catch(NoSuchMethodException ex) {
        return false;
      }
    }
  };

  /** Hexadecimal digits used for {@code \}{@code uXXXX} escape sequences. */
  private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();

  /** JSON document, collected while the protocol is being iterated. */
  private final StringBuilder json = new StringBuilder();

  /** {@code true} for indented output, {@code false} for compact output. */
  private final boolean prettyFormat;

  /** Message formatter of the protocol factory, set by {@code init}. */
  private MessageFormatter<M> messageFormatter;

  /** Writer state for each nesting level of the JSON document. */
  private State[] stateStack;

  /** Index of the current nesting level in {@link #stateStack}. */
  private int stateStackTopIdx;

  /** Property name to be written before the next value, or {@code null} if there is none. */
  private String nameBeforeValue;


  /**
   * Creates a new JSON formatter with pretty-formatting enabled.
   */
  public JsonProtocolFormatter() {
    this(true);
  }


  /**
   * Creates a new JSON formatter.
   *
   * @param prettyFormat  {@code true} for indented output, {@code false} for compact output
   */
  public JsonProtocolFormatter(boolean prettyFormat) {
    this.prettyFormat = prettyFormat;
  }


  /** {@inheritDoc} */
  @Override
  @MustBeInvokedByOverriders
  public void init(@NotNull ProtocolFactory<M> factory, @NotNull MessageMatcher matcher, int estimatedGroupDepth)
  {
    messageFormatter = factory.getMessageFormatter();

    json.setLength(0);

    stateStack = new State[(estimatedGroupDepth + 1) * 3 + 2];
    stateStack[0] = State.DOCUMENT_0;
    stateStackTopIdx = 0;

    nameBeforeValue = null;
  }


  /** {@inheritDoc} */
  @Override
  public final void protocolStart() {
    beginArray();
  }


  /** {@inheritDoc} */
  @Override
  public final void protocolEnd() {
    endArray();
  }


  /** {@inheritDoc} */
  @Override
  public final void groupStart(@NotNull GroupStartEntry<M> group)
  {
    beginObject();

    final var message = group.getGroupMessage();
    final var groupEntries = new TreeMap<String,Object>();

    groupEntries.put("level", levelToString(message.getLevel()));
    groupEntries.put("message", messageFormatter.formatMessage(message));
    groupEntries.put("group", true);

    decorateGroupEntries(group, groupEntries);

    groupEntries.forEach((key,value) -> name(key).value(value));

    name("messages");
    beginArray();
  }


  /**
   * Provides the JSON object entries for a group start. It can be overridden to customize the values generated in the
   * JSON object.
   * <p>
   * On method entry, the {@code groupEntries} map already contains values for {@code level}, {@code message} and
   * {@code group}. The default implementation adds {@code group-message}, {@code creation-time}, {@code message-id},
   * {@code level-severity} and optionally {@code name}.
   * <p>
   * By overriding this method, additional entries can be added and existing ones can be overridden or deleted.
   * <p>
   * Entry values are limited to string, number and boolean. Arrays and complex objects are not converted properly.
   *
   * @param group         group start entry, not {@code null}
   * @param groupEntries  modifiable map containing key/value entries for the JSON object representing the group, not
   *                      {@code null}
   */
  @Contract(mutates = "param2")
  protected void decorateGroupEntries(@NotNull GroupStartEntry<M> group, @NotNull Map<String,Object> groupEntries)
  {
    final var name = group.getName();
    if (name != null)
      groupEntries.put("name", name);

    final var message = group.getGroupMessage();

    groupEntries.put("group-message", true);
    groupEntries.put("creation-time", ofEpochMilli(message.getTimeMillis()).toString());
    groupEntries.put("message-id", message.getMessageId());
    groupEntries.put("level-severity", message.getLevel().severity());
  }


  /** {@inheritDoc} */
  @Override
  public final void groupEnd(@NotNull GroupEndEntry<M> groupEnd)
  {
    endArray();
    endObject();
  }


  /** {@inheritDoc} */
  @Override
  public final void message(@NotNull MessageEntry<M> message)
  {
    beginObject();

    final var messageEntries = new TreeMap<String,Object>();

    messageEntries.put("level", levelToString(message.getLevel()));
    messageEntries.put("message", messageFormatter.formatMessage(message));
    messageEntries.put("group", false);

    decorateMessageEntries(message, messageEntries);

    messageEntries.forEach((key,value) -> name(key).value(value));

    if (!message.isGroupMessage())
    {
      final var tagNames = extractTagNames(message);

      if (tagNames != null)
      {
        name("tags");
        beginArray();
        tagNames.forEach(this::value);
        endArray();
      }
    }

    endObject();
  }


  /**
   * Provides the JSON object entries for a message. It can be overridden to customize the values generated in the JSON
   * object.
   * <p>
   * On method entry, the {@code messageEntries} map already contains values for {@code level}, {@code message} and
   * {@code group}. The default implementation adds {@code group-message}, {@code creation-time}, {@code message-id},
   * {@code level-severity} and {@code throwable}.
   * <p>
   * By overriding this method, additional entries can be added and existing ones can be overridden or deleted.
   * <p>
   * Entry values are limited to string, number and boolean. Arrays and complex objects are not converted properly.
   *
   * @param message         message entry, not {@code null}
   * @param messageEntries  modifiable map containing key/value entries for the JSON object representing the message,
   *                        not {@code null}
   */
  @Contract(mutates = "param2")
  protected void decorateMessageEntries(@NotNull MessageEntry<M> message, @NotNull Map<String,Object> messageEntries)
  {
    messageEntries.put("message-id", message.getMessageId());
    messageEntries.put("creation-time", ofEpochMilli(message.getTimeMillis()).toString());
    messageEntries.put("group-message", message.isGroupMessage());
    messageEntries.put("level-severity", message.getLevel().severity());
    messageEntries.put("throwable", message.getThrowable() != null);
  }


  /**
   * Extracts the tag names from {@code message}. This method is invoked during formatting to decorate the {@code tags}
   * property of a JSON object representing a message. It is not invoked for group messages.
   * <p>
   * If this method returns {@code null}, the {@code tags} property will be omitted. Otherwise, it will produce
   * something similar to:
   *
   * <pre>
   *   {
   *     ...
   *     "tags": [ "my-tag1", "my-tag2" ]
   *   }
   * </pre>
   *
   * The default implementation returns the tag names from the message without the default tag or {@code null} if the
   * default tag is the only tag.
   *
   * @param message  message entry, not {@code null}
   *
   * @return  set containing tag names or {@code null}
   */
  @Contract(pure = true)
  protected Set<String> extractTagNames(@NotNull MessageEntry<M> message)
  {
    final var tagNames = new TreeSet<>(message.getTagNames());

    tagNames.remove(DEFAULT_TAG_NAME);

    return tagNames.isEmpty() ? null : tagNames;
  }


  /**
   * Translates {@code level} to its string representation.
   * <p>
   * The default implementation returns the lowercase {@link Object#toString() toString()} representation of the level
   * (e.g. {@code info} for {@link Level.Shared#INFO}), converted independently of the default locale. Levels which do
   * not provide their own {@code toString()} implementation, like levels created as lambda expressions, are represented
   * by their severity (e.g. {@code 250}).
   *
   * @param level  level, not {@code null}
   *
   * @return  string representing the level, never {@code null}
   */
  @Contract(pure = true)
  protected @NotNull String levelToString(@NotNull Level level)
  {
    return HAS_OWN_TO_STRING.get(level.getClass())
        ? level.toString().toLowerCase(ROOT)
        : Integer.toString(level.severity());
  }


  /** {@inheritDoc} */
  @Override
  @Language("JSON")
  public final String getResult() {
    return json.toString();
  }


  /**
   * Opens a new JSON array in the output.
   */
  protected final void beginArray()
  {
    writeNameBeforeValue();
    json.append('[');

    stateStack[++stateStackTopIdx] = State.ARRAY_0;
  }


  /**
   * Closes the current JSON array in the output.
   */
  protected final void endArray()
  {
    if (stateStack[stateStackTopIdx--] == State.ARRAY_N)
      newline();

    json.append(']');
  }


  /**
   * Opens a new JSON object in the output.
   */
  protected final void beginObject()
  {
    writeNameBeforeValue();
    json.append('{');

    stateStack[++stateStackTopIdx] = State.OBJECT_0;
  }


  /**
   * Closes the current JSON object in the output.
   */
  protected final void endObject()
  {
    if (stateStack[stateStackTopIdx--] == State.OBJECT_N)
      newline();

    json.append('}');
  }


  /**
   * Sets the property name for the next value to be written.
   *
   * @param name  JSON property name, not {@code null}
   *
   * @return  this formatter, for method chaining
   */
  protected final @NotNull JsonProtocolFormatter<M> name(@NotNull String name)
  {
    nameBeforeValue = name;
    return this;
  }


  /**
   * Writes a JSON value. Supported types are {@code null}, {@link Boolean}, {@link CharSequence} and {@link Number}.
   * Numbers are always converted to and serialized as {@code long}.
   * <p>
   * Values of any other type are not supported: no value is written for them, which results in invalid JSON.
   *
   * @param value  value to write, or {@code null}
   */
  protected final void value(Object value)
  {
    writeNameBeforeValue();

    switch(value)
    {
      case null -> json.append("null");
      case Boolean b -> json.append(b.booleanValue());
      case CharSequence charSequence -> string(charSequence.toString());
      case Number number -> json.append(number.longValue());
      default -> {}
    }
  }


  /**
   * Starts a new line, indented according to the current nesting level, if pretty formatting is enabled.
   */
  private void newline()
  {
    if (prettyFormat)
      json.append('\n').repeat("  ", stateStackTopIdx);
  }


  /**
   * Writes a quoted and escaped JSON string.
   *
   * @param value  string to write, not {@code null}
   */
  private void string(@NotNull String value)
  {
    json.append('"');

    for(int i = 0, n = value.length(); i < n; i++)
      string_escape(value.charAt(i));

    json.append('"');
  }


  /**
   * Writes a single string character, escaping it if required. Characters outside printable US-ASCII and the characters
   * {@code <}, {@code >}, {@code &} and {@code =} are written as unicode escape sequences.
   *
   * @param c  character to write
   */
  private void string_escape(char c)
  {
    switch(c)
    {
      case '"' -> json.append("\\\"");
      case '\\' -> json.append("\\\\");
      case '\b' -> json.append("\\b");
      case '\f' -> json.append("\\f");
      case '\n' -> json.append("\\n");
      case '\r' -> json.append("\\r");
      case '\t' -> json.append("\\t");

      default -> {
        // make sure we're producing us-ascii compatible output
        if (c >= ' ' && c < '\u0080' && c != '<' && c != '>' && c != '&' && c != '=')
          json.append(c);
        else
        {
          json.append("\\u")
              .append(HEX_DIGITS[c >> 12])
              .append(HEX_DIGITS[(c >> 8) & 0xf])
              .append(HEX_DIGITS[(c >> 4) & 0xf])
              .append(HEX_DIGITS[c & 0xf]);
        }
      }
    }
  }


  /**
   * Writes the pending property name, if any, followed by the separators required before the next value and updates the
   * writer state of the current nesting level.
   */
  private void writeNameBeforeValue()
  {
    if (nameBeforeValue != null)
    {
      if (stateStack[stateStackTopIdx] == State.OBJECT_N)
        json.append(',');

      newline();
      string(nameBeforeValue);

      stateStack[stateStackTopIdx] = State.NAME_WITHOUT_VALUE;
      nameBeforeValue = null;
    }

    switch(stateStack[stateStackTopIdx])
    {
      case DOCUMENT_0:
        stateStack[stateStackTopIdx] = State.DOCUMENT_N;
        break;

      case ARRAY_0:
        stateStack[stateStackTopIdx] = State.ARRAY_N;
        newline();
        break;

      case ARRAY_N:
        json.append(',');
        newline();
        break;

      case NAME_WITHOUT_VALUE:
        json.append(prettyFormat ? ": " : ":");
        stateStack[stateStackTopIdx] = State.OBJECT_N;
        break;
    }
  }




  /**
   * Writer state of a nesting level in the JSON document. The suffix {@code _0} denotes a level without values yet, the
   * suffix {@code _N} a level that already contains at least one value:
   * <ul>
   *   <li>{@code DOCUMENT_0}, {@code DOCUMENT_N}: top level of the document, before and after the root value</li>
   *   <li>{@code ARRAY_0}, {@code ARRAY_N}: inside an array, without and with elements</li>
   *   <li>{@code OBJECT_0}, {@code OBJECT_N}: inside an object, without and with properties</li>
   *   <li>{@code NAME_WITHOUT_VALUE}: inside an object, after a property name has been written and before its value</li>
   * </ul>
   */
  private enum State {
    DOCUMENT_0, DOCUMENT_N, ARRAY_0, ARRAY_N, OBJECT_0, OBJECT_N, NAME_WITHOUT_VALUE
  }
}
