---
icon: material/message-cog-outline
---

# Message Processor

The `MessageProcessor<M>` interface defines a single method, `processMessage(String)`, that transforms the string
provided by application code into the internal representation `M` paired with a unique message identifier. The
identifier is later available via `getMessageId()` on the stored message. Several built-in processors cover the most
common scenarios.


## Unresolvable Messages

Processors backed by a lookup (map, properties, resource bundle, and the message-format `MessageAccessor` without
parser fallback) throw a `ProtocolException` if the string passed to `message()` or `setGroupMessage()` is an unknown
key. The exception is propagated to the caller at that point: no message is added to the protocol, and a group header
message is left unchanged.

```java
try {
  protocol.error().message("UNKNOWN-KEY");
} catch (ProtocolException ex) {
  // the key could not be resolved; the protocol is unchanged
}
```

Code that records messages with keys that may be missing, e.g. while validating input, should therefore make sure the
keys exist, or use a processor that does not fail for unknown keys, such as `StringMessageProcessor` or
`MessageAccessorMessageProcessor` with parser fallback.
