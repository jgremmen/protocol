# Level Resolver

The four level keywords and the names of `Level.Shared` cover the predefined levels. Applications with
[user-defined levels](../../configuration/user-defined-levels.md) need `level(...)` and `between(...)` to understand
their names as well. A level resolver translates such names. It is a `Function<String,Level>` that receives the name as
written in the expression and returns the level, or `null` for unknown names.

A resolver is passed to the constructor `MessageMatcherParser(ClassLoader, Function<String,Level>)`. The resolver is
consulted first; only if it returns `null` or throws an exception are the names of `Level.Shared` tried. If both fail,
the expression is rejected with a syntax error, which has the resolver's exception as its cause. A resolver can
therefore be as simple as the `valueOf` method of an enum.

The lowercase keywords `debug`, `info`, `warn` and `error` bypass the resolver and always denote the levels of
`Level.Shared`. Only identifiers and quoted strings reach it, so `level(Warn)` and `level('warn')` are passed to the
resolver, while `level(warn)` is not.

The parser is not a `ProtocolMessageMatcher` itself. To install it on a factory, `setMessageMatcher(...)` takes a small
adapter that delegates both methods to the parser.

```java title="ParserSetup.java"
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.ProtocolMessageMatcher;
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import de.sayayi.lib.protocol.matcher.parser.MessageMatcherParser;

public class ParserSetup
{
  // application levels with readable names
  enum AppLevel implements Level
  {
    TRACE(50), NOTICE(250), CRITICAL(500);

    private final int severity;

    AppLevel(int severity) {
      this.severity = severity;
    }

    @Override
    public int severity() {
      return severity;
    }
  }

  public static void main(String[] args)
  {
    MessageMatcherParser parser = new MessageMatcherParser(
        null, name -> AppLevel.valueOf(name.toUpperCase()));

    StringProtocolFactory factory =
        StringProtocolFactory.createPlainTextFactory();
    factory.setMessageMatcher(new ProtocolMessageMatcher() {
      @Override
      public MessageMatcher parseMessageMatcher(String expression) {
        return parser.parseMessageMatcher(expression);
      }

      @Override
      public TagSelector parseTagSelector(String expression) {
        return parser.parseTagSelector(expression);
      }
    });

    System.out.println(factory.parseMessageMatcher("level(notice)"));
    // prints: level(NOTICE)

    System.out.println(
        factory.parseMessageMatcher("between(trace, info)"));
    // prints: between(TRACE,INFO)
  }
}
```

The first constructor argument is the class loader that resolves class names in `throwable(...)`. With `null`, the
class loader of the parser is used. Applications whose exception classes are not visible to the parser's class
loader, as in some plugin systems, pass a suitable class loader.

`setMessageMatcher(...)` changes a shared factory. It should be called once while the application is configured,
before the factory is used by several threads, as the [Thread Safety](../../reference/thread-safety.md) page explains.
