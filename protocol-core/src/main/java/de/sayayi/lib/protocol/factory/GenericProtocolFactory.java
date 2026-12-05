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
package de.sayayi.lib.protocol.factory;

import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolMessageMatcher;
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.exception.MessageMatcherException;
import de.sayayi.lib.protocol.internal.ProtocolImpl;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static java.lang.Thread.currentThread;
import static java.util.Objects.requireNonNull;


/**
 * Default implementation of {@link ProtocolFactory} that combines a {@link MessageProcessor} and
 * a {@link MessageFormatter} to create protocol instances. The message matcher is detected via
 * {@link ServiceLoader} or can be set explicitly.
 * <p>
 * A factory can be shared between threads once it has been configured, provided its message processor and message
 * formatter are thread safe. {@link #setMessageMatcher(ProtocolMessageMatcher)} is not synchronized and is therefore
 * meant to be called during setup, before the factory is shared.
 *
 * @param <M>  internal message object type
 *
 * @author Jeroen Gremmen
 * @since 1.6.0
 */
public class GenericProtocolFactory<M> implements ProtocolFactory<M>
{
  /** Source of the unique ids assigned to factory instances. */
  private static final AtomicInteger FACTORY_ID = new AtomicInteger(0);

  /**
   * Message matchers detected via {@link ServiceLoader}, keyed by the class loader used for service discovery. Both the
   * class loader and the matcher are referenced weakly, so the cache never keeps a class loader alive.
   */
  private static final Map<ClassLoader,WeakReference<ProtocolMessageMatcher>> DETECTED_MESSAGE_MATCHERS =
      new WeakHashMap<>();

  /** Unique id of this factory, used in {@link #toString()}. */
  private final int id;

  /** Processor converting message keys or texts into internal message objects. */
  private final @NotNull MessageProcessor<M> messageProcessor;

  /** Formatter rendering internal message objects into text. */
  private final @NotNull MessageFormatter<M> messageFormatter;

  /** Message matcher used to parse matcher and tag selector expressions. */
  private @NotNull ProtocolMessageMatcher messageMatcher;


  /**
   * Creates a new protocol factory using the context class loader to detect the message matcher.
   *
   * @param messageProcessor  processor for converting message strings, not {@code null}
   * @param messageFormatter  formatter for rendering messages, not {@code null}
   */
  public GenericProtocolFactory(@NotNull MessageProcessor<M> messageProcessor,
                                @NotNull MessageFormatter<M> messageFormatter) {
    this(messageProcessor, messageFormatter, currentThread().getContextClassLoader());
  }


  /**
   * Creates a new protocol factory using the given class loader to detect the message matcher.
   *
   * @param messageProcessor  processor for converting message strings, not {@code null}
   * @param messageFormatter  formatter for rendering messages, not {@code null}
   * @param classLoader       class loader used for service discovery, or {@code null}
   */
  public GenericProtocolFactory(@NotNull MessageProcessor<M> messageProcessor,
                                @NotNull MessageFormatter<M> messageFormatter,
                                ClassLoader classLoader) {
    this(messageProcessor, messageFormatter, detectMessageMatcher(classLoader));
  }


  /**
   * Creates a new protocol factory with an explicit message matcher.
   *
   * @param messageProcessor  processor for converting message strings, not {@code null}
   * @param messageFormatter  formatter for rendering messages, not {@code null}
   * @param messageMatcher    message matcher for parsing expressions, not {@code null}
   */
  public GenericProtocolFactory(@NotNull MessageProcessor<M> messageProcessor,
                                @NotNull MessageFormatter<M> messageFormatter,
                                @NotNull ProtocolMessageMatcher messageMatcher)
  {
    this.messageProcessor = requireNonNull(messageProcessor, "messageProcessor must not be null");
    this.messageFormatter = requireNonNull(messageFormatter, "messageFormatter must not be null");
    this.messageMatcher = requireNonNull(messageMatcher, "messageMatcher must not be null");

    id = FACTORY_ID.incrementAndGet();
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull MessageProcessor<M> getMessageProcessor() {
    return messageProcessor;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull MessageFormatter<M> getMessageFormatter() {
    return messageFormatter;
  }


  /**
   * Associates a protocol message matcher with this factory, replacing the previous message matcher.
   *
   * @param messageMatcher   protocol message matcher instance, not {@code null}
   *
   * @since 1.2.1
   */
  public void setMessageMatcher(@NotNull ProtocolMessageMatcher messageMatcher) {
    this.messageMatcher = requireNonNull(messageMatcher, "messageMatcher must not be null");
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull MessageMatcher parseMessageMatcher(@NotNull String messageMatcherExpression)
  {
    return messageMatcher.parseMessageMatcher(
        requireNonNull(messageMatcherExpression, "messageMatcherExpression must not be null"));
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull TagSelector parseTagSelector(@NotNull String tagSelectorExpression)
  {
    return messageMatcher.parseTagSelector(
        requireNonNull(tagSelectorExpression, "tagSelectorExpression must not be null"));
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Protocol<M> createProtocol() {
    return new ProtocolImpl<>(this);
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull String toString() {
    return "ProtocolFactory(id=" + id + ')';
  }


  /**
   * Detects a {@link ProtocolMessageMatcher} implementation via {@link ServiceLoader}. If none is found, a fallback
   * that throws on any parse request is returned.
   * <p>
   * The detected matcher is cached per class loader and shared by all factories created for that class loader, so the
   * class path or module path is scanned only once.
   *
   * @param classLoader  class loader to use for service discovery, or {@code null}
   *
   * @return  detected or fallback message matcher, never {@code null}
   */
  @Contract(pure = true)
  protected static @NotNull ProtocolMessageMatcher detectMessageMatcher(ClassLoader classLoader)
  {
    synchronized(DETECTED_MESSAGE_MATCHERS) {
      var messageMatcherRef = DETECTED_MESSAGE_MATCHERS.get(classLoader);
      var messageMatcher = messageMatcherRef == null ? null : messageMatcherRef.get();

      if (messageMatcher == null)
      {
        messageMatcher = ServiceLoader
            .load(ProtocolMessageMatcher.class, classLoader)
            .findFirst()
            .orElseGet(NotSupportedMessageMatcher::new);

        DETECTED_MESSAGE_MATCHERS.put(classLoader, new WeakReference<>(messageMatcher));
      }

      return messageMatcher;
    }
  }




  /**
   * Fallback {@link ProtocolMessageMatcher} that throws {@link MessageMatcherException} for all parse operations. Used
   * when no matcher implementation is available via service loading.
   */
  protected static final class NotSupportedMessageMatcher implements ProtocolMessageMatcher
  {
    /** Creates the fallback matcher; instances are created by {@link #detectMessageMatcher(ClassLoader)} only. */
    private NotSupportedMessageMatcher() {
    }


    /**
     * Always fails, as no message matcher implementation is available.
     *
     * @param messageMatcherExpression  message matcher expression, ignored
     *
     * @return  never returns normally
     *
     * @throws MessageMatcherException  always
     */
    @Override
    public @NotNull MessageMatcher parseMessageMatcher(@NotNull String messageMatcherExpression) {
      throw new MessageMatcherException("parseMessageMatcher not supported");
    }


    /**
     * Always fails, as no message matcher implementation is available.
     *
     * @param tagSelectorExpression  tag selector expression, ignored
     *
     * @return  never returns normally
     *
     * @throws MessageMatcherException  always
     */
    @Override
    public @NotNull TagSelector parseTagSelector(@NotNull String tagSelectorExpression) {
      throw new MessageMatcherException("parseTagSelector not supported");
    }


    /** {@inheritDoc} */
    @Override
    public String toString() {
      return "not supported";
    }
  }
}
