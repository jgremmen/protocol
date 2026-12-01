# ToStringMessageFormatter

`ToStringMessageFormatter` returns the message without any parameter substitution. It suits messages whose text is
complete when it is recorded, and protocols whose parameters are meant for matchers or custom protocol formatters
rather than for the text.

`ToStringMessageFormatter.IDENTITY` is the formatter for `M = String`; it returns the stored string. It is the
formatter of `StringProtocolFactory.createPlainTextFactory()`. `ToStringMessageFormatter.getInstance()` returns a
formatter for any message type, which calls `toString()` on the message object.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasParamValue;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol
    .warn()
    .message("Order {0} has no delivery address")
    .with("0", "1002");

String tree = protocol.toStringTree();
// ■──Order {0} has no delivery address  {level=WARN,tags=[default]}

boolean order1002 = protocol.matches(hasParamValue("0", "1002"));
// order1002 == true: the parameter is stored, but not substituted
```

The placeholder appears unchanged in the output. Parameters are still stored with the message, so matchers and
custom protocol formatters can use them.
