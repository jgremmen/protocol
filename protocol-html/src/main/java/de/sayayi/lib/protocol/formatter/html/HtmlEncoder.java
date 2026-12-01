package de.sayayi.lib.protocol.formatter.html;

import org.intellij.lang.annotations.Language;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;


/**
 * Abstract base class for HTML encoding strategies. Implementations delegate to a specific HTML escaping library
 * (e.g. Spring Web, Guava, Apache Commons Text, Unbescape, or OWASP).
 * <p>
 * A single shared instance is obtained through {@link #getInstance()}. It is resolved on first use, with the following
 * precedence:
 * <ol>
 *   <li>
 *     Custom implementations registered with {@link ServiceLoader}. If several providers are registered, the first one
 *     in service loader iteration order is used. This order depends on the module path and class path layout and should
 *     not be relied upon; register at most one provider.
 *   </li>
 *   <li>
 *     The bridge to the first library found on the class path, probed in this order: Spring Web, Google Guava, Apache
 *     Commons Text, Unbescape and OWASP Java Encoder.
 *   </li>
 * </ol>
 * Service providers are looked up with the context class loader of the thread calling {@link #getInstance()} first. The
 * libraries are probed with the class loader of this class, as the bridges are linked against that class loader. The
 * resolved encoder is cached and shared by all callers, regardless of their context class loader.
 * <p>
 * To use a specific encoder regardless of the providers and libraries present, pass it to the formatter explicitly,
 * e.g. {@link HtmlProtocolFormatter#HtmlProtocolFormatter(HtmlEncoder)}.
 * <p>
 * Implementations must be thread safe, as the instance returned by {@link #getInstance()} is shared.
 *
 * @author Jeroen Gremmen
 * @since 1.6.0
 *
 * @see CommonsTextHtmlEncoder
 * @see GuavaHtmlEncoder
 * @see OwaspHtmlEncoder
 * @see SpringWebHtmlEncoder
 * @see UnbescapeHtmlEncoder
 */
@SuppressWarnings("SpellCheckingInspection")
public abstract class HtmlEncoder
{
  /** Bridge class names by the class name of the library they require, in probing order. */
  private static final Map<String,String> ENCODER_MAP = new LinkedHashMap<>();

  /** Lock guarding the resolution of {@link #INSTANCE}. */
  private static final Lock LOCK = new ReentrantLock();

  /** Shared encoder instance, or {@code null} if it has not been resolved yet. */
  private static volatile HtmlEncoder INSTANCE = null;


  static
  {
    ENCODER_MAP.put("org.springframework.web.util.HtmlUtils", "SpringWebHtmlEncoder");
    ENCODER_MAP.put("com.google.common.html.HtmlEscapers", "GuavaHtmlEncoder");
    ENCODER_MAP.put("org.apache.commons.text.StringEscapeUtils", "CommonsTextHtmlEncoder");
    ENCODER_MAP.put("org.unbescape.html.HtmlEscape", "UnbescapeHtmlEncoder");
    ENCODER_MAP.put("org.owasp.encoder.Encode", "OwaspHtmlEncoder");
  }


  /**
   * Encodes the given plain text for safe inclusion in HTML content.
   * <p>
   * The result is safe to be used as element content. It is not guaranteed to be safe inside attribute values, as some
   * encoders do not escape all quote characters.
   *
   * @param text  plain text to encode, not {@code null}
   *
   * @return  HTML-encoded text, never {@code null}
   */
  @Contract(pure = true)
  public abstract @Language("HTML") @NotNull String encodeHtml(@NotNull String text);


  /**
   * Returns the shared {@link HtmlEncoder} instance. On first invocation, the encoder is resolved via
   * {@link ServiceLoader} or by probing the classpath for known HTML escaping libraries, as described in the
   * {@linkplain HtmlEncoder class documentation}. The resolved instance is cached.
   *
   * @return  shared encoder instance, never {@code null}
   *
   * @throws IllegalStateException  if neither a service provider nor a supported HTML encoding library is found, or if
   *                                the bridge to a library found on the class path cannot be initialized
   */
  public static @NotNull HtmlEncoder getInstance()
  {
    var instance = INSTANCE;
    if (instance == null)
    {
      LOCK.lock();
      try {
        if ((instance = INSTANCE) == null)
        {
          instance = ServiceLoader
              .load(HtmlEncoder.class)
              .findFirst()
              .orElseGet(HtmlEncoder::probeForImplementations);

          if (instance == null)
          {
            throw new IllegalStateException("no html encoders found, please provide any of " +
               ENCODER_MAP.keySet());
          }

          INSTANCE = instance;
        }
      } finally {
        LOCK.unlock();
      }
    }

    return instance;
  }


  /**
   * Probes the class path for the supported HTML encoding libraries, in the order of {@link #ENCODER_MAP}, and creates
   * the bridge to the first library found.
   *
   * @return  bridge to the first library found, or {@code null} if none of the libraries is present
   *
   * @throws IllegalStateException  if the bridge to the library found cannot be initialized
   */
  @Contract(pure = true)
  private static HtmlEncoder probeForImplementations()
  {
    // the bridges are linked against the class loader of this class, so the libraries must be visible to it
    final var classLoader = HtmlEncoder.class.getClassLoader();

    for(final var encoderEntry: ENCODER_MAP.entrySet())
    {
      try {
        Class.forName(encoderEntry.getKey(), false, classLoader);
      } catch(ClassNotFoundException ex) {
        continue;  // library not present
      }

      return createBridge(encoderEntry.getKey(), encoderEntry.getValue());
    }

    return null;
  }


  /**
   * Creates the bridge to a library found on the class path and verifies that it is linked correctly by encoding an
   * empty string.
   *
   * @param libraryClassName  name of the library class that was found, used in the error message, not {@code null}
   * @param bridgeClassName   simple name of the bridge class in this package, not {@code null}
   *
   * @return  initialized bridge, never {@code null}
   *
   * @throws IllegalStateException  if the bridge cannot be instantiated or is not linked correctly
   */
  private static @NotNull HtmlEncoder createBridge(@NotNull String libraryClassName, @NotNull String bridgeClassName)
  {
    try {
      final var encoder = (HtmlEncoder)Class
          .forName(HtmlEncoder.class.getPackageName() + '.' + bridgeClassName)
          .getDeclaredConstructor()
          .newInstance();

      //noinspection ResultOfMethodCallIgnored
      encoder.encodeHtml("");

      return encoder;
    } catch(ReflectiveOperationException | LinkageError ex) {
      throw new IllegalStateException("failed to initialize html encoder " + bridgeClassName + " for " +
          libraryClassName, ex);
    }
  }
}
