# HTML Encoding

Message texts often contain values entered by users, such as names or file names. Written into HTML without escaping,
a value like `<script>` would be executed by the browser. The formatter therefore escapes every message text with an
`HtmlEncoder` before writing it. The escaped text is safe as element content, which is where the formatter places it.
It is not guaranteed to be safe inside attribute values, because some of the supported libraries do not escape all
quote characters.

`HtmlEncoder.getInstance()` returns the encoder used by the no-argument constructors. It resolves the encoder on its
first call and returns the same instance afterwards.

1. A custom `HtmlEncoder` registered as a service provider takes precedence. Providers are looked up with the
   `ServiceLoader` of the calling thread's context class loader, and on the module path with the providers declared
   by modules. If several providers are registered, the first one found is used, so at most one should be registered.
2. Otherwise, the supported libraries are probed in the order of the table on the
   [Installation](../../getting-started/installation.md#transitive-dependencies) page. The probing uses the class loader
   of `protocol-html`, so the library must be visible to that class loader.

If neither a provider nor a library is found, `getInstance()` throws an `IllegalStateException`, and so do the
no-argument constructors of the formatter. The same exception occurs if a library is found but cannot be used, for
example because of an incompatible version; the probing then does not continue with the next library.

The bridges to the supported libraries are public classes of package `de.sayayi.lib.protocol.formatter.html`:
`SpringWebHtmlEncoder`, `GuavaHtmlEncoder`, `CommonsTextHtmlEncoder`, `UnbescapeHtmlEncoder` and `OwaspHtmlEncoder`.
An application that wants a particular library, regardless of the classpath, passes an instance to the formatter's
constructor. A custom encoder extends `HtmlEncoder` and implements `encodeHtml(String)`. Encoders are shared between
formatters and threads, so implementations must be thread safe.

```java title="SimpleHtmlEncoder.java"
import de.sayayi.lib.protocol.formatter.html.HtmlEncoder;

// escapes the five characters with a special meaning in HTML
public final class SimpleHtmlEncoder extends HtmlEncoder
{
  @Override
  public String encodeHtml(String text)
  {
    var html = new StringBuilder(text.length() + 16);

    for(int i = 0; i < text.length(); i++)
    {
      char c = text.charAt(i);
      switch(c)
      {
        case '<' -> html.append("&lt;");
        case '>' -> html.append("&gt;");
        case '&' -> html.append("&amp;");
        case '"' -> html.append("&quot;");
        case '\'' -> html.append("&#39;");
        default -> html.append(c);
      }
    }

    return html.toString();
  }
}
```

To make such an encoder the result of `getInstance()`, it is registered as a service provider: on the class path with
the file `META-INF/services/de.sayayi.lib.protocol.formatter.html.HtmlEncoder` containing the class name, and on the
module path with a `provides de.sayayi.lib.protocol.formatter.html.HtmlEncoder with ...` clause.

