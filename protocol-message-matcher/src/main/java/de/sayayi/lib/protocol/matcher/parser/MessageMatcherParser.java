/*
 * Copyright 2022 Jeroen Gremmen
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
package de.sayayi.lib.protocol.matcher.parser;

import de.sayayi.lib.antlr4.AbstractAntlr4Parser;
import de.sayayi.lib.antlr4.AbstractVocabulary;
import de.sayayi.lib.antlr4.syntax.GenericSyntaxErrorFormatter;
import de.sayayi.lib.antlr4.syntax.SyntaxErrorFormatter;
import de.sayayi.lib.antlr4.walker.Walker;
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.ProtocolMessageMatcher;
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import de.sayayi.lib.protocol.matcher.MessageMatchers;
import de.sayayi.lib.protocol.matcher.internal.BooleanMatcher;
import de.sayayi.lib.protocol.matcher.internal.Conjunction;
import de.sayayi.lib.protocol.matcher.internal.Disjunction;
import de.sayayi.lib.protocol.matcher.internal.LevelMatcher;
import de.sayayi.lib.protocol.matcher.internal.Negation;
import de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherBaseListener;
import de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherErrorStrategy;
import de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer;
import org.antlr.v4.runtime.BufferedTokenStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.LexerNoViableAltException;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.Vocabulary;
import org.antlr.v4.runtime.misc.IntervalSet;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;
import java.util.regex.PatternSyntaxException;

import static de.sayayi.lib.antlr4.walker.Walker.WALK_EXIT_RULES_HEAP;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.inGroup;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.inGroupRegex;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.ALL_OF;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.AND;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.ANY;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.ANY_OF;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.BETWEEN;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.COMMA;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.DEBUG;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.ERROR;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.HAS_PARAM;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.HAS_PARAM_VALUE;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.IDENTIFIER;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.INFO;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.IN_GROUP;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.IN_GROUP_REGEX;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.IN_ROOT;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.LEVEL;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.L_PAREN;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.MESSAGE;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.NONE;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.NONE_OF;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.NOT;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.OR;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.QUALIFIED_CLASS_NAME;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.R_PAREN;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.STRING;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.TAG;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.THROWABLE;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.WARN;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherLexer.WS;
import static de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherParser.*;
import static java.lang.Character.digit;
import static java.util.Locale.ROOT;
import static java.util.stream.Collectors.toList;


/**
 * Parser for message matcher and tag selector expressions.
 * <p>
 * The parser converts the textual expression language (e.g. {@code "warn and any-of(ui, support)"}) into
 * {@link MessageMatcher} and {@link TagSelector} instances. It is registered as {@link ProtocolMessageMatcher} service,
 * so protocol factories detect it automatically if this module is present on the class path or module path. A parser
 * with a custom class loader or level resolver can be installed on a factory directly, using
 * {@link de.sayayi.lib.protocol.factory.GenericProtocolFactory#setMessageMatcher(ProtocolMessageMatcher)
 * setMessageMatcher(parser)}.
 * <p>
 * Instances are immutable and thread safe; each parse operation uses its own lexer and parser.
 * <p>
 * Class names in {@code throwable(...)} expressions are resolved without initializing the class, so parsing an
 * expression never runs static initializers. A class that cannot be found or loaded, or that is not a
 * {@link Throwable}, is reported as a syntax error.
 *
 * @author Jeroen Gremmen
 * @since 1.2.0  (refactored in 1.6.0, 1.7.0)
 */
public final class MessageMatcherParser implements ProtocolMessageMatcher
{
  /**
   * Shared parser instance without a custom level resolver, resolving throwable classes using the class loader of this
   * module.
   */
  public static final MessageMatcherParser INSTANCE = new MessageMatcherParser(null, null);

  /** ANTLR based parser performing the actual parsing. */
  private final @NotNull Antlr4Parser parser;


  /**
   * Creates a new message matcher parser.
   *
   * @param classLoader    class loader used to resolve throwable class names in {@code throwable(...)} expressions, or
   *                       {@code null} to use the class loader of this module
   * @param levelResolver  function resolving custom level names used in {@code level(...)} and {@code between(...)}
   *                       expressions, or {@code null} to support the shared levels only. The function returns
   *                       {@code null} for unknown level names. If it throws an exception instead, the name is still
   *                       checked against the shared levels; if it does not match either, the exception is reported as
   *                       the cause of the syntax error.
   */
  public MessageMatcherParser(ClassLoader classLoader, Function<String,Level> levelResolver) {
    parser = new Antlr4Parser(classLoader, levelResolver);
  }


  /**
   * Parses a message matcher expression.
   *
   * @param messageMatcherText  message matcher expression, not {@code null}
   *
   * @return  message matcher, never {@code null}
   *
   * @throws MessageMatcherParserException  if the expression contains a syntax error
   */
  @Override
  @Contract(pure = true)
  public @NotNull MessageMatcher parseMessageMatcher(@NotNull String messageMatcherText) {
    return parser.parseMessageMatcher(messageMatcherText);
  }


  /**
   * Parses a tag selector expression.
   *
   * @param tagSelectorText  tag selector expression, not {@code null}
   *
   * @return  tag selector, never {@code null}
   *
   * @throws MessageMatcherParserException  if the expression contains a syntax error
   */
  @Override
  @Contract(pure = true)
  public @NotNull TagSelector parseTagSelector(@NotNull String tagSelectorText) {
    return parser.parseTagSelector(tagSelectorText);
  }




  /**
   * ANTLR based implementation of the parser. It is kept private, so that the types of the antlr4-runtime-ext library
   * do not become part of the public API of this class.
   */
  private static final class Antlr4Parser extends AbstractAntlr4Parser
  {
    /** Formatter rendering the expression with a marker below the erroneous part, for syntax error messages. */
    private static final SyntaxErrorFormatter SYNTAX_ERROR_FORMATTER =
        new GenericSyntaxErrorFormatter(1, 0, 0, "> ");

    /** Class loader used to resolve the class names in {@code throwable(...)} expressions. */
    private final ClassLoader classLoader;

    /** Function resolving custom level names, or {@code null} to support the shared levels only. */
    private final Function<String,Level> levelResolver;


    /**
     * Creates a new ANTLR based parser.
     *
     * @param classLoader    class loader used to resolve throwable class names, or {@code null} to use the class loader
     *                       of this module
     * @param levelResolver  function resolving custom level names, or {@code null}
     */
    private Antlr4Parser(ClassLoader classLoader, Function<String,Level> levelResolver)
    {
      super(SYNTAX_ERROR_FORMATTER);

      this.classLoader = classLoader != null ? classLoader : MessageMatcherParser.class.getClassLoader();
      this.levelResolver = levelResolver;
    }


    /**
     * Parses a message matcher expression.
     *
     * @param messageMatcherText  message matcher expression, not {@code null}
     *
     * @return  message matcher, never {@code null}
     *
     * @throws MessageMatcherParserException  if the expression contains a syntax error
     */
    @Contract(pure = true)
    @NotNull MessageMatcher parseMessageMatcher(@NotNull String messageMatcherText)
    {
      return parse(new Lexer(messageMatcherText), Parser::new, Parser::parseMatcher,
          new Listener(), ctx -> ctx.matcher);
    }


    /**
     * Parses a tag selector expression.
     *
     * @param tagSelectorText  tag selector expression, not {@code null}
     *
     * @return  tag selector, never {@code null}
     *
     * @throws MessageMatcherParserException  if the expression contains a syntax error
     */
    @Contract(pure = true)
    @NotNull TagSelector parseTagSelector(@NotNull String tagSelectorText)
    {
      return parse(new Lexer(tagSelectorText), Parser::new, Parser::parseTagSelector,
          new Listener(), ctx -> ctx.selector);
    }


    /**
     * {@inheritDoc}
     * <p>
     * Syntax errors are reported as {@link MessageMatcherParserException}.
     */
    @Override
    protected @NotNull RuntimeException createException(
        @NotNull Token startToken, @NotNull Token stopToken, @NotNull String formattedMessage,
        @NotNull String errorMsg, Exception cause) {
      return new MessageMatcherParserException(errorMsg, formattedMessage, cause);
    }


    /** {@inheritDoc} */
    @Override
    protected @NotNull String createTokenRecognitionMessage(@NotNull org.antlr.v4.runtime.Lexer lexer,
                                                            @NotNull String text, boolean hasEOF) {
      return "message matcher syntax error at " + getQuotedDisplayText(text);
    }


    /** Tokens expected where a message matcher may start, reported as {@code "expecting message matcher"}. */
    private static final IntervalSet IVS_MATCHER = new IntervalSet(
        ANY, NONE, NOT, THROWABLE, TAG, ANY_OF, ALL_OF, NONE_OF, HAS_PARAM, HAS_PARAM_VALUE, DEBUG,
        INFO, WARN, ERROR, LEVEL, BETWEEN, MESSAGE, IN_GROUP, IN_GROUP_REGEX, IN_ROOT, AND, OR,
        L_PAREN, STRING, IDENTIFIER);
    /** Tokens expected where a tag name may occur, reported as {@code "expecting tag name"}. */
    private static final IntervalSet IVS_TAGNAME = new IntervalSet(STRING, IDENTIFIER);

    /**
     * {@inheritDoc}
     * <p>
     * Expected token sets for a message matcher or a tag name are reported with a short, descriptive message instead of
     * a list of all expected tokens.
     */
    @Override
    protected @NotNull String createInputMismatchMessage(@NotNull org.antlr.v4.runtime.Parser parser,
                                                         @NotNull IntervalSet expectedTokens,
                                                         Token mismatchLocationNearToken)
    {
      if (IVS_MATCHER.equals(expectedTokens))
        return "expecting message matcher";

      if (IVS_TAGNAME.equals(expectedTokens))
        return "expecting tag name";

      return super.createInputMismatchMessage(parser, expectedTokens, mismatchLocationNearToken);
    }




    /**
     * Lexer for matcher and tag selector expressions, reporting unexpected input as syntax error.
     */
    private static final class Lexer extends MessageMatcherLexer
    {
      /**
       * Creates a lexer for the given expression.
       *
       * @param matcherText  matcher or tag selector expression, not {@code null}
       */
      private Lexer(@NotNull String matcherText) {
        super(CharStreams.fromString(matcherText));
      }


      /**
       * {@inheritDoc}
       * <p>
       * The vocabulary provides readable token names for syntax error messages.
       */
      @Override
      public Vocabulary getVocabulary() {
        return Antlr4Parser.VOCABULARY;
      }


      /**
       * {@inheritDoc}
       * <p>
       * The error is reported as {@code "unexpected input at: ..."}, located at the unexpected input.
       */
      @Override
      public void notifyListeners(LexerNoViableAltException ex)
      {
        var token = getTokenFactory().create(_tokenFactorySourcePair, SKIP, null,
            _channel, _tokenStartCharIndex, _input.index(), _tokenStartLine,
            _tokenStartCharPositionInLine);

        getErrorListenerDispatch().syntaxError(this, token, _tokenStartLine,
            _tokenStartCharPositionInLine,
            "unexpected input at: " + getErrorDisplay(token.getText()), ex);
      }
    }




    /**
     * Parser for matcher and tag selector expressions, using {@link MessageMatcherErrorStrategy} for error reporting.
     */
    private static final class Parser
        extends de.sayayi.lib.protocol.matcher.parser.antlr.MessageMatcherParser
    {
      /**
       * Creates a parser for the tokens of the given lexer.
       *
       * @param lexer  lexer providing the tokens, not {@code null}
       */
      private Parser(@NotNull Lexer lexer)
      {
        super(new BufferedTokenStream(lexer));

        setErrorHandler(new MessageMatcherErrorStrategy());
      }


      /**
       * {@inheritDoc}
       * <p>
       * The vocabulary provides readable token names for syntax error messages.
       */
      @Override
      public Vocabulary getVocabulary() {
        return Antlr4Parser.VOCABULARY;
      }
    }




    /**
     * Parse tree listener building the matchers and tag selectors bottom up. Each exit method stores the result for its
     * rule in the parse tree context, where it is picked up by the exit method of the enclosing rule.
     */
    private final class Listener extends MessageMatcherBaseListener implements WalkerSupplier
    {
      /**
       * {@inheritDoc}
       * <p>
       * The parse tree is walked visiting exit rules only.
       */
      @Override
      public @NotNull Walker getWalker() {
        return WALK_EXIT_RULES_HEAP;
      }


      /**
       * Sets the result of a complete message matcher expression.
       */
      @Override
      public void exitParseMatcher(ParseMatcherContext ctx) {
        ctx.matcher = ctx.compoundMatcher().matcher;
      }


      /**
       * Sets the result of a complete tag selector expression.
       */
      @Override
      public void exitParseTagSelector(ParseTagSelectorContext ctx) {
        ctx.selector = ctx.compoundTagSelector().selector.asTagSelector();
      }


      /**
       * Combines the operands of an {@code and} expression into a conjunction.
       */
      @Override
      public void exitAndMatcher(AndMatcherContext ctx)
      {
        ctx.matcher = Conjunction.of(
            ctx.compoundMatcher()
                .stream()
                .map(ec -> ec.matcher)
                .toArray(MessageMatcher[]::new));
      }


      /**
       * Combines the operands of an {@code or} expression into a disjunction.
       */
      @Override
      public void exitOrMatcher(OrMatcherContext ctx)
      {
        ctx.matcher = Disjunction.of(
            ctx.compoundMatcher()
                .stream()
                .map(ec -> ec.matcher)
                .toArray(MessageMatcher[]::new));
      }


      /**
       * Negates the operand of a {@code not} expression, or passes on a parenthesized matcher.
       */
      @Override
      public void exitNotMatcher(NotMatcherContext ctx)
      {
        final var expr = ctx.compoundMatcher().matcher;
        ctx.matcher = ctx.NOT() != null ? Negation.of(expr) : expr;
      }


      /**
       * Passes on a matcher atom as junction.
       */
      @Override
      public void exitToMatcher(ToMatcherContext ctx) {
        ctx.matcher = ctx.matcherAtom().matcher.asJunction();
      }


      /**
       * Creates the constant matcher for {@code any} or {@code none}.
       */
      @Override
      public void exitBooleanMatcher(BooleanMatcherContext ctx) {
        ctx.matcher = ctx.ANY() != null ? BooleanMatcher.ANY : BooleanMatcher.NONE;
      }


      /**
       * Creates the matcher for {@code throwable} or {@code throwable(class)}. The class is resolved without being
       * initialized; a class that cannot be found or loaded, or that is not a throwable, is reported as syntax error.
       */
      @Override
      @SuppressWarnings("unchecked")
      public void exitThrowableMatcher(ThrowableMatcherContext ctx)
      {
        var qualifiedName = ctx.QUALIFIED_CLASS_NAME();
        if (qualifiedName == null)
          ctx.matcher = MessageMatchers.hasThrowable();
        else
        {
          final var qualifiedNameText = qualifiedName.getText();
          Class<?> clazz = null;

          // never initialize the class: its static initializer must not run while parsing an expression
          try {
            clazz = Class.forName(qualifiedNameText, false, classLoader);
          } catch(ClassNotFoundException | LinkageError ignored) {
          }

          if (clazz == null || !Throwable.class.isAssignableFrom(clazz))
          {
            syntaxError("class not found or not of type Throwable")
                .with(qualifiedName)
                .report();
          }

          ctx.matcher = MessageMatchers.hasThrowable((Class<? extends Throwable>)clazz);
        }
      }


      /**
       * Passes on a tag matcher.
       */
      @Override
      public void exitTagMatcher(TagMatcherContext ctx) {
        ctx.matcher = ctx.tagMatcherAtom().matcher;
      }


      /**
       * Creates the matcher for {@code has-param(name)} or {@code has-param-value(name)}.
       */
      @Override
      public void exitParamMatcher(ParamMatcherContext ctx)
      {
        final var paramName = ctx.string().str;

        ctx.matcher = ctx.HAS_PARAM() != null
            ? MessageMatchers.hasParam(paramName)
            : MessageMatchers.hasParamValue(paramName);
      }


      /**
       * Creates the matcher for a level, e.g. {@code warn} or {@code level(name)}.
       */
      @Override
      public void exitLevelMatcher(LevelMatcherContext ctx)
      {
        final var levelShared = ctx.levelShared();
        ctx.matcher = LevelMatcher.of(levelShared != null ? levelShared.lvl : ctx.level().lvl);
      }


      /**
       * Creates the matcher for {@code between(low, high)}, reporting a syntax error if the lowest level is more severe
       * than the highest level.
       */
      @Override
      public void exitBetweenMatcher(BetweenMatcherContext ctx)
      {
        final var levels = ctx.level();
        final var levelLow = levels.get(0).lvl;
        final var levelHigh = levels.get(1).lvl;

        if (Level.compare(levelLow, levelHigh) > 0)
        {
          syntaxError("lowest level must not be more severe than highest level")
              .withStart(levels.get(0))
              .withStop(levels.get(1))
              .report();
        }

        ctx.matcher = MessageMatchers.between(levelLow, levelHigh);
      }


      /**
       * Creates the matcher for {@code message(id)}.
       */
      @Override
      public void exitMessageMatcher(MessageMatcherContext ctx) {
        ctx.matcher = MessageMatchers.hasMessage(ctx.string().str);
      }


      /**
       * Creates the matcher for {@code in-group}, {@code in-group(name)} or {@code in-group-regex(regex)}, reporting an
       * invalid regular expression as syntax error.
       */
      @Override
      public void exitInGroupMatcher(InGroupMatcherContext ctx)
      {
        final var groupName = ctx.string();

        if (groupName == null)
          ctx.matcher = MessageMatchers.inGroup();
        else if (ctx.IN_GROUP() != null)
          ctx.matcher = inGroup(groupName.str);
        else
        {
          try {
            ctx.matcher = inGroupRegex(groupName.str);
          } catch(PatternSyntaxException ex) {
            syntaxError("invalid regular expression: " + ex.getDescription())
                .with(groupName)
                .withCause(ex)
                .report();
          }
        }
      }


      /**
       * Creates the matcher for {@code in-root}.
       */
      @Override
      public void exitInRootMatcher(InRootMatcherContext ctx) {
        ctx.matcher = MessageMatchers.inRoot();
      }


      /**
       * Combines the operands of an {@code and} tag selector expression into a conjunction.
       */
      @Override
      public void exitAndTagSelector(AndTagSelectorContext ctx)
      {
        ctx.selector = Conjunction.of(
            ctx.compoundTagSelector()
                .stream()
                .map(ec -> ec.selector)
                .toArray(MessageMatcher[]::new));
      }


      /**
       * Combines the operands of an {@code or} tag selector expression into a disjunction.
       */
      @Override
      public void exitOrTagSelector(OrTagSelectorContext ctx)
      {
        ctx.selector = Disjunction.of(
            ctx.compoundTagSelector()
                .stream()
                .map(ec -> ec.selector)
                .toArray(MessageMatcher[]::new));
      }


      /**
       * Negates the operand of a {@code not} tag selector expression, or passes on a parenthesized selector.
       */
      @Override
      public void exitNotTagSelector(NotTagSelectorContext ctx)
      {
        final var expr = ctx.compoundTagSelector().selector;
        ctx.selector = ctx.NOT() != null ? Negation.of(expr) : expr;
      }


      /**
       * Passes on a tag selector atom as junction.
       */
      @Override
      public void exitToTagSelector(ToTagSelectorContext ctx) {
        ctx.selector = ctx.tagSelectorAtom().selector.asJunction();
      }


      /**
       * Creates the selector for a tag matcher atom, {@code any} or {@code none}.
       */
      @Override
      public void exitTagSelectorAtom(TagSelectorAtomContext ctx)
      {
        final var tagExpression = ctx.tagMatcherAtom();

        ctx.selector = tagExpression != null
            ? tagExpression.matcher
            : ctx.ANY() != null
                  ? BooleanMatcher.ANY
                  : BooleanMatcher.NONE;
      }


      /**
       * Creates the matcher for a tag name, {@code any-of(...)}, {@code all-of(...)} or {@code none-of(...)}.
       */
      @Override
      public void exitTagMatcherAtom(TagMatcherAtomContext ctx)
      {
        var tagName = ctx.tagName();
        if (tagName != null)
          ctx.matcher = MessageMatchers.hasTag(tagName.tag);
        else
        {
          final var tagNameList = ctx.tagNameList().tags;

          switch(getTerminalToken(ctx, 0).getType())
          {
            case ANY_OF -> ctx.matcher = MessageMatchers.hasAnyOf(tagNameList);
            case ALL_OF -> ctx.matcher = MessageMatchers.hasAllOf(tagNameList);
            case NONE_OF -> ctx.matcher = MessageMatchers.hasNoneOf(tagNameList);
          }
        }
      }


      /**
       * Collects the tag names of a tag name list.
       */
      @Override
      public void exitTagNameList(TagNameListContext ctx) {
        ctx.tags = ctx.tagName().stream().map(tnc -> tnc.tag).collect(toList());
      }


      /**
       * Sets the tag name, taken from a string or an identifier.
       */
      @Override
      public void exitTagName(TagNameContext ctx)
      {
        var stringContext = ctx.string();
        ctx.tag = stringContext != null ? stringContext.str : ctx.getChild(0).getText();
      }


      /**
       * Resolves a level name, using the level resolver first and the shared levels second, and reports unknown levels
       * as syntax error.
       */
      @Override
      public void exitLevel(LevelContext ctx)
      {
        var levelShared = ctx.levelShared();
        if (levelShared != null)
          ctx.lvl = levelShared.lvl;
        else
        {
          final var stringContext = ctx.string();
          final var name = stringContext != null ? stringContext.str : ctx.getChild(0).getText();

          RuntimeException resolverException = null;

          try {
            ctx.lvl = levelResolver == null ? null : levelResolver.apply(name);
          } catch(RuntimeException ex) {
            // the shared levels are checked before the failure is reported
            resolverException = ex;
          }

          if (ctx.lvl == null)
          {
            for(var level: Level.Shared.values())
              if (level.name().equalsIgnoreCase(name))
              {
                ctx.lvl = level;
                return;
              }

            final var syntaxError = syntaxError("unknown level '" + name + "'").with(ctx);

            if (resolverException != null)
              syntaxError.withCause(resolverException);

            syntaxError.report();
          }
        }
      }


      /**
       * Resolves the name of a shared level.
       */
      @Override
      public void exitLevelShared(LevelSharedContext ctx) {
        ctx.lvl = Level.Shared.valueOf(ctx.getChild(0).getText().toUpperCase(ROOT));
      }


      /**
       * Converts a quoted string literal into its value, resolving the escape sequences {@code \}{@code xHH} and
       * {@code \}{@code uHHHH} and passing on any other escaped character as is.
       */
      @Override
      public void exitString(StringContext ctx)
      {
        final var str = ctx.STRING().getText().toCharArray();
        final var s = new StringBuilder();
        char c;

        for(int i = 1, n = str.length - 1; i < n; i++)
        {
          if ((c = str[i]) == '\\')
            switch(c = str[++i])
            {
              case 'x':
                c = (char)(digit(str[i + 1], 16) * 16 + digit(str[i + 2], 16));
                i += 2;
                break;

              case 'u':
                c = (char)(digit(str[i + 1], 16) * 4096 + digit(str[i + 2], 16) * 256 +
                           digit(str[i + 3], 16) * 16 + digit(str[i + 4], 16));
                i += 4;
                break;
            }

          s.append(c);
        }

        ctx.str = s.toString();
      }
    }




    /** Vocabulary with the literal and display names of all tokens, used in syntax error messages. */
    private static final Vocabulary VOCABULARY = new AbstractVocabulary() {
      @Override
      protected void addTokens()
      {
        add(ANY, "'any'", "ANY");
        add(NONE, "'none'", "NONE");
        add(NOT, "'not'", "NOT");
        add(THROWABLE, "'throwable'", "THROWABLE");
        add(TAG, "'tag'", "TAG");
        add(ANY_OF, "'any-of'", "ANY_OF");
        add(ALL_OF, "'all-of'", "ALL_OF");
        add(NONE_OF, "'none-of'", "NONE_OF");
        add(HAS_PARAM, "'has-param'", "HAS_PARAM");
        add(HAS_PARAM_VALUE, "'has-param-value'", "HAS_PARAM_VALUE");
        add(DEBUG, "'debug'", "DEBUG");
        add(INFO, "'info'", "INFO");
        add(WARN, "'warn'", "WARN");
        add(ERROR, "'error'", "ERROR");
        add(LEVEL, "'level'", "LEVEL");
        add(MESSAGE, "'message'", "MESSAGE");
        add(IN_GROUP, "'in-group'", "IN_GROUP");
        add(IN_GROUP_REGEX, "'in-group-regex'", "IN_GROUP_REGEX");
        add(IN_ROOT, "'in-root'", "IN_ROOT");
        add(AND, "'and'", "AND");
        add(OR, "'or'", "OR");
        add(BETWEEN, "'between'", "BETWEEN");
        add(L_PAREN, "'('", "L_PAREN");
        add(R_PAREN, "')'", "R_PAREN");
        add(COMMA, "','", "COMMA");
        add(STRING, "string", "STRING");
        add(QUALIFIED_CLASS_NAME, "qualified class name", "QUALIFIED_CLASS_NAME");
        add(IDENTIFIER, "identifier", "IDENTIFIER");
        add(WS, "whitespace", "WS");
      }
    };
  }




  /**
   * {@link ProtocolMessageMatcher} service implementation delegating to {@link #INSTANCE}.
   */
  public static final class Service implements ProtocolMessageMatcher
  {
    /** {@inheritDoc} */
    @Override
    public @NotNull MessageMatcher parseMessageMatcher(@NotNull String messageMatcherExpression) {
      return INSTANCE.parseMessageMatcher(messageMatcherExpression);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull TagSelector parseTagSelector(@NotNull String tagSelectorExpression) {
      return INSTANCE.parseTagSelector(tagSelectorExpression);
    }
  }
}
