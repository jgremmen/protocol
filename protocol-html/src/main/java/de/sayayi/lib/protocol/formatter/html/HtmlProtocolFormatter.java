/*
 * Copyright 2019 Jeroen Gremmen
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
package de.sayayi.lib.protocol.formatter.html;

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol.GenericMessageWithLevel;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;
import de.sayayi.lib.protocol.ProtocolFormatter;
import de.sayayi.lib.protocol.ProtocolIterator.GroupEndEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.formatter.internal.LevelNames;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.MustBeInvokedByOverriders;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.regex.Pattern;

import static de.sayayi.lib.protocol.Level.SORT_DESCENDING;
import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static java.util.Collections.unmodifiableSequencedSet;
import static java.util.Map.entry;
import static java.util.Map.ofEntries;
import static java.util.Objects.requireNonNull;


/**
 * A {@link ProtocolFormatter} that renders protocol entries as an HTML unordered list structure. Messages and group
 * headers are output as {@code <li>} elements within nested {@code <ul>} lists, with CSS classes for level and depth.
 * <p>
 * Subclasses can override the various hook methods ({@code *Class}, {@code *PrefixHtml}, {@code *SuffixHtml}) to
 * customize the generated HTML without changing the overall structure.
 * <p>
 * Message texts are encoded with an {@link HtmlEncoder}. CSS class names are validated and are never encoded.
 * <p>
 * A formatter collects its output in internal state and is therefore not thread safe. It can be reused for another
 * protocol, as {@link #init(ProtocolFactory, MessageMatcher, int) init} resets that state.
 *
 * @param <M>  internal message object type
 *
 * @author Jeroen Gremmen
 * @since 0.2.0
 *
 * @see WithFontAwesome
 */
@SuppressWarnings("unused")
public class HtmlProtocolFormatter<M> implements ProtocolFormatter<M,String>
{
  /** Valid CSS class name, which can be written into a {@code class} attribute without encoding. */
  private static final Pattern CLASS_NAME_PATTERN = Pattern.compile("[A-Za-z0-9_-]+");

  /**
   * Encoder used to encode message texts.
   *
   * @since 1.6.0
   */
  protected final HtmlEncoder encoder;

  /** HTML output, collected while the protocol is being iterated. */
  protected final StringBuilder html = new StringBuilder();

  /**
   * Message formatter of the protocol factory, set by {@code init}.
   *
   * @since 0.7.0
   */
  protected MessageFormatter<M> messageFormatter;

  /** Number of currently open nesting elements ({@code div}, {@code ul}, {@code li}), used for indentation. */
  private int nesting;


  /**
   * Creates a new HTML formatter using the default {@link HtmlEncoder}.
   *
   * @throws IllegalStateException  if no default HTML encoder is available
   *
   * @see HtmlEncoder#getInstance()
   */
  public HtmlProtocolFormatter() {
    this(HtmlEncoder.getInstance());
  }


  /**
   * Creates a new HTML formatter using the given {@link HtmlEncoder}.
   *
   * @param encoder  HTML encoder to use for escaping text, not {@code null}
   *
   * @since 1.6.0
   */
  public HtmlProtocolFormatter(@NotNull HtmlEncoder encoder) {
    this.encoder = requireNonNull(encoder, "encoder must not be null");
  }


  /** {@inheritDoc} */
  @Override
  @MustBeInvokedByOverriders
  public void init(@NotNull ProtocolFactory<M> factory, @NotNull MessageMatcher matcher, int estimatedGroupDepth)
  {
    messageFormatter = factory.getMessageFormatter();
    html.setLength(0);
    nesting = 0;
  }


  /** {@inheritDoc} */
  @Override
  public void protocolStart()
  {
    openElement("<div" + classFromArray("protocol", protocolStartDivClass()) + '>');
    openElement("<ul" + classFromArray("depth-0", protocolStartUlClass()) + '>');
  }


  /**
   * Returns an additional CSS class for the protocol wrapper {@code <div>} element.
   *
   * @return  CSS class name, or {@code null} for none
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected String protocolStartDivClass() {
    return null;
  }


  /**
   * Returns an additional CSS class for the top-level {@code <ul>} element.
   *
   * @return  CSS class name, or {@code null} for none
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected String protocolStartUlClass() {
    return null;
  }


  /** {@inheritDoc} */
  @Override
  public void protocolEnd()
  {
    closeElement("</ul>");
    closeElement("</div>");
  }


  /** {@inheritDoc} */
  @Override
  public void message(@NotNull MessageEntry<M> message)
  {
    final var liClasses = new String[] { levelToHtmlClass(message.getLevel()), messageLiClass(message) };
    final var liSpanClasses = new String[] {
        message.isGroupMessage() ? "group-message" : null, "message", messageSpanClass(message)
    };

    // a message is a leaf: a complete <li> element on a single line
    indent();
    html.append("<li").append(classFromArray(liClasses)).append('>')
        .append(messagePrefixHtml(message))
        .append("<span").append(classFromArray(liSpanClasses)).append('>')
        .append(messageToHtml(message)).append("</span>")
        .append(messageSuffixHtml(message))
        .append("</li>\n");
  }


  /**
   * Returns an additional CSS class for a message {@code <li>} element.
   *
   * @param message  message entry, not {@code null}
   *
   * @return  CSS class name, or {@code null} for none
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected String messageLiClass(@NotNull MessageEntry<M> message) {
    return null;
  }


  /**
   * Returns an additional CSS class for the message text {@code <span>} element.
   *
   * @param message  message entry, not {@code null}
   *
   * @return  CSS class name, or {@code null} for none
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected String messageSpanClass(@NotNull MessageEntry<M> message) {
    return null;
  }


  /**
   * Returns HTML to insert before the message text span.
   *
   * @param message  message entry, not {@code null}
   *
   * @return  prefix HTML, never {@code null}
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected @NotNull String messagePrefixHtml(@NotNull MessageEntry<M> message) {
    return "";
  }


  /**
   * Returns HTML to insert after the message text span.
   *
   * @param message  message entry, not {@code null}
   *
   * @return  suffix HTML, never {@code null}
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected @NotNull String messageSuffixHtml(@NotNull MessageEntry<M> message) {
    return "";
  }


  /** {@inheritDoc} */
  @Override
  public void groupStart(@NotNull GroupStartEntry<M> group)
  {
    final var message = group.getGroupMessage();

    // the group header item stays open; the list with the group entries is nested inside it
    openElement("<li" + classFromArray(levelToHtmlClass(message.getLevel()), groupHeaderLiClass(message)) + '>' +
        groupHeaderPrefixHtml(message) +
        "<span" + classFromArray("group", groupHeaderLiSpanClass(message)) + '>' + messageToHtml(message) + "</span>" +
        groupHeaderSuffixHtml(message));
    openElement("<ul" + classFromArray("depth-" + group.getDepth(), "group", groupStartUlClass(group)) + '>');
  }


  /**
   * Converts a level to the CSS class of the {@code <li>} element of a message or group header.
   * <p>
   * The default implementation returns {@code level-} followed by the lowercase {@link Object#toString() toString()}
   * representation of the level (e.g. {@code level-info} for {@link Level.Shared#INFO}), converted independently of the
   * default locale. Levels which do not provide their own {@code toString()} implementation, like levels created as
   * lambda expressions, are represented by their severity (e.g. {@code level-250}). The severity is also used if the
   * lowercase level name is not a valid CSS class name (see {@link #classFromArray(String...)}), e.g. because it
   * contains spaces or quotes.
   * <p>
   * Overriding implementations return the complete class name; no prefix is added.
   *
   * @param level  message level, not {@code null}
   *
   * @return  CSS class name for the level, or {@code null} to omit the level class
   */
  @Contract(pure = true)
  protected String levelToHtmlClass(@NotNull Level level)
  {
    final var levelName = LevelNames.name(level);

    return levelName != null && CLASS_NAME_PATTERN.matcher(levelName).matches()
        ? "level-" + levelName
        : "level-" + level.severity();
  }


  /**
   * Formats the given message with the factory's message formatter and encodes the result as HTML.
   *
   * @param message  message to convert, not {@code null}
   *
   * @return  HTML encoded message text, never {@code null}
   *
   * @since 1.7.0
   */
  @Contract(pure = true)
  protected @NotNull String messageToHtml(@NotNull GenericMessageWithLevel<M> message) {
    return encoder.encodeHtml(messageFormatter.formatMessage(message));
  }


  /**
   * Returns an additional CSS class for a group header {@code <li>} element.
   *
   * @param message  group header message, not {@code null}
   *
   * @return  CSS class name, or {@code null} for none
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected String groupHeaderLiClass(@NotNull GenericMessageWithLevel<M> message) {
    return null;
  }


  /**
   * Returns an additional CSS class for the group header text {@code <span>} element.
   *
   * @param message  group header message, not {@code null}
   *
   * @return  CSS class name, or {@code null} for none
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected String groupHeaderLiSpanClass(@NotNull GenericMessageWithLevel<M> message) {
    return null;
  }


  /**
   * Returns HTML to insert before the group header text span.
   *
   * @param message  group header message, not {@code null}
   *
   * @return  prefix HTML, never {@code null}
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected @NotNull String groupHeaderPrefixHtml(@NotNull GenericMessageWithLevel<M> message) {
    return "";
  }


  /**
   * Returns HTML to insert after the group header text span.
   *
   * @param message  group header message, not {@code null}
   *
   * @return  suffix HTML, never {@code null}
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected @NotNull String groupHeaderSuffixHtml(@NotNull GenericMessageWithLevel<M> message) {
    return "";
  }


  /**
   * Returns an additional CSS class for a group's {@code <ul>} element.
   *
   * @param group  group start entry, not {@code null}
   *
   * @return  CSS class name, or {@code null} for none
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected String groupStartUlClass(@NotNull GroupStartEntry<M> group) {
    return null;
  }


  /** {@inheritDoc} */
  @Override
  public void groupEnd(@NotNull GroupEndEntry<M> groupEnd)
  {
    closeElement("</ul>");
    closeElement("</li>");
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull String getResult() {
    return html.toString();
  }


  /**
   * Builds a {@code class="..."} attribute string from the given class names. Each element contains a single class
   * name; {@code null} and empty elements are ignored. Returns an empty string if no class names are provided.
   * <p>
   * Class names are written into the attribute as-is, so they are restricted to ASCII letters, digits, {@code _} and
   * {@code -}. This prevents class names returned by overridden hooks or icon mappings from breaking out of the
   * attribute.
   *
   * @param classNames  CSS class names to include, one class name per element
   *
   * @return  HTML class attribute string, never {@code null}
   *
   * @throws IllegalArgumentException  if a class name contains characters other than ASCII letters, digits, {@code _}
   *                                   and {@code -}
   *
   * @since 0.7.0
   */
  @Contract(pure = true)
  protected @NotNull String classFromArray(String ... classNames)
  {
    final var cls = new StringJoiner(" ", " class=\"", "\"").setEmptyValue("");

    if (classNames != null)
      for(var className: classNames)
        if (className != null && !className.isEmpty())
        {
          if (!CLASS_NAME_PATTERN.matcher(className).matches())
            throw new IllegalArgumentException("invalid css class name '" + className + "'");

          cls.add(className);
        }

    return cls.toString();
  }


  /**
   * Appends the indentation for the current position to the HTML output: 2 spaces for each currently open nesting
   * element ({@code div}, {@code ul} or {@code li}).
   *
   * @since 1.7.0
   */
  @Contract(mutates = "this")
  protected void indent() {
    html.repeat("  ", nesting);
  }


  /**
   * Appends {@code startTag} as a new line and increases the indentation for the content of the element.
   *
   * @param startTag  start tag including any content on the same line, not {@code null}
   */
  private void openElement(@NotNull String startTag)
  {
    indent();
    html.append(startTag).append('\n');
    nesting++;
  }


  /**
   * Decreases the indentation and appends {@code endTag} as a new line.
   *
   * @param endTag  end tag, not {@code null}
   */
  private void closeElement(@NotNull String endTag)
  {
    nesting--;
    indent();
    html.append(endTag).append('\n');
  }




  /**
   * HTML protocol formatter that renders list item icons using <a href="https://fontawesome.com/">Font Awesome</a>.
   * Icons are selected based on the message level using a configurable level-to-icon-class mapping.
   * <p>
   * Pre-configured icon maps for Font Awesome 4 ({@link #FA4_LEVEL_ICON_CLASSES}) and Font Awesome 5
   * ({@link #FA5_LEVEL_ICON_CLASSES}) are provided.
   *
   * @param <M>  internal message object type
   *
   * @since 0.7.0
   */
  @SuppressWarnings("JavadocLinkAsPlainText")
  public static class WithFontAwesome<M> extends HtmlProtocolFormatter<M>
  {
    /**
     * Font Awesome 4 default icons.
     * <p>
     * Add the following link to your html page:
     * <br>
     * <pre>
     *   &lt;link rel="stylesheet"
     *         href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/4.7.0/css/font-awesome.min.css"
     *         integrity="sha512-SfTiTlX6kk+qitfevl/7LibUOeJWlt9rbyDn92a1DqWOw9vWG2MFoays0sgObmWazO5BQPiFucnnEAjpAB+/Sw=="
     *         crossorigin="anonymous"/&gt;
     * </pre>
     */
    public static final Map<Level,List<String>> FA4_LEVEL_ICON_CLASSES = ofEntries(
        entry(ERROR, List.of("fa", "fa-times")),
        entry(WARN, List.of("fa", "fa-exclamation-triangle")),
        entry(INFO, List.of("fa", "fa-info-circle")),
        entry(DEBUG, List.of("fa", "fa-puzzle-piece")),
        entry(LOWEST, List.of("fa", "fa-wrench"))
    );


    /**
     * Font Awesome 5 default icons.
     * <p>
     * Add the following link to your html page:
     * <br>
     * <pre>
     *   &lt;link rel="stylesheet"
     *         href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/5.15.4/css/all.min.css"
     *         integrity="sha512-1ycn6IcaQQ40/MKBW2W4Rhis/DbILU74C1vSrLJxCq57o941Ym01SwNsOMqvEBFlcgUa6xLiPY/NS5R+E6ztJQ=="
     *         crossorigin="anonymous"/&gt;
     * </pre>
     */
    public static final Map<Level,List<String>> FA5_LEVEL_ICON_CLASSES = ofEntries(
        entry(ERROR, List.of("fas", "fa-times")),
        entry(WARN, List.of("fas", "fa-exclamation-triangle")),
        entry(INFO, List.of("fas", "fa-info-circle")),
        entry(DEBUG, List.of("fas", "fa-puzzle-piece")),
        entry(LOWEST, List.of("fas", "fa-wrench"))
    );


    /** Icon class names by level, sorted from the most to the least severe level. */
    private final NavigableMap<Level,Set<String>> levelIconMap;


    /**
     * Creates a new Font Awesome HTML formatter with the given level-to-icon-class mapping, using the default
     * {@link HtmlEncoder}.
     *
     * @param levelIconMap  mapping from severity level to Font Awesome CSS class names, not {@code null}
     *
     * @throws IllegalStateException     if no default HTML encoder is available
     * @throws IllegalArgumentException  if an icon class name contains characters other than ASCII letters, digits,
     *                                   {@code _} and {@code -}
     *
     * @see HtmlEncoder#getInstance()
     */
    public WithFontAwesome(@NotNull Map<Level,? extends Collection<String>> levelIconMap) {
      this(HtmlEncoder.getInstance(), levelIconMap);
    }


    /**
     * Creates a new Font Awesome HTML formatter with the given HTML encoder and level-to-icon-class mapping.
     *
     * @param encoder       HTML encoder to use for escaping text, not {@code null}
     * @param levelIconMap  mapping from severity level to Font Awesome CSS class names, not {@code null}
     *
     * @throws IllegalArgumentException  if an icon class name contains characters other than ASCII letters, digits,
     *                                   {@code _} and {@code -}
     *
     * @since 1.7.0
     */
    public WithFontAwesome(@NotNull HtmlEncoder encoder, @NotNull Map<Level,? extends Collection<String>> levelIconMap)
    {
      super(encoder);

      this.levelIconMap = levelIconMap
          .entrySet()
          .stream()
          .collect(
              () -> new TreeMap<>(SORT_DESCENDING),
              (map, entry) ->
                  map.put(entry.getKey(), toIconClassNames(entry.getValue())),
              TreeMap::putAll);
    }


    /**
     * Validates the given icon class names and returns them as an unmodifiable set, keeping their order.
     *
     * @param iconClassNames  Font Awesome CSS class names, not {@code null}
     *
     * @return  unmodifiable set of icon class names, never {@code null}
     *
     * @throws IllegalArgumentException  if an icon class name is not a valid CSS class name
     */
    @Contract(pure = true)
    private static @NotNull Set<String> toIconClassNames(@NotNull Collection<String> iconClassNames)
    {
      for(var iconClassName: iconClassNames)
        if (iconClassName != null && !iconClassName.isEmpty() && !CLASS_NAME_PATTERN.matcher(iconClassName).matches())
          throw new IllegalArgumentException("invalid css class name '" + iconClassName + "'");

      return unmodifiableSequencedSet(new LinkedHashSet<>(iconClassNames));
    }


    /** {@inheritDoc} */
    @Override
    protected @NotNull String protocolStartUlClass() {
      return "fa-ul";
    }


    /** {@inheritDoc} */
    @Override
    protected String groupStartUlClass(@NotNull GroupStartEntry<M> group) {
      return "fa-ul";
    }


    /** {@inheritDoc} */
    @Override
    protected @NotNull String messagePrefixHtml(@NotNull MessageEntry<M> message) {
      return htmlPart(getIconClassName(message));
    }


    /** {@inheritDoc} */
    @Override
    protected @NotNull String groupHeaderPrefixHtml(@NotNull GenericMessageWithLevel<M> message) {
      return htmlPart(getIconClassName(message));
    }


    /**
     * Generates the Font Awesome icon HTML for the given icon class names.
     *
     * @param iconClassNames  Font Awesome CSS class names, not {@code null}
     *
     * @return  HTML for the icon element, never {@code null}
     *
     * @throws IllegalArgumentException  if an icon class name is not a valid CSS class name
     *
     * @since 1.7.0
     */
    @Contract(pure = true)
    protected @NotNull String htmlPart(@NotNull Set<String> iconClassNames) {
      return "<span class=\"fa-li\"><i" + classFromArray(iconClassNames.toArray(String[]::new)) + "></i></span>";
    }


    /**
     * Determines the Font Awesome icon classes for the given message's level. These are the classes mapped to the most
     * severe level in the level-to-icon map whose severity is not above the message level.
     *
     * @param message  message to get the icon classes for, not {@code null}
     *
     * @return  unmodifiable set of Font Awesome CSS class names, or an empty set if no mapping matches
     */
    @Contract(pure = true)
    protected @NotNull Set<String> getIconClassName(@NotNull GenericMessageWithLevel<M> message)
    {
      final var levelIconClassEntry = levelIconMap.ceilingEntry(message.getLevel());
      return levelIconClassEntry == null ? Set.of() : levelIconClassEntry.getValue();
    }
  }
}
