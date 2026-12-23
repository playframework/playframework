<!--- Copyright (C) from 2022 The Play Framework Contributors <https://github.com/playframework>, 2011-2021 Lightbend Inc. <https://www.lightbend.com> -->

# What's new in Play 3.1 (maybe 4.0)

This section highlights the new features of Play 3.1. If you want to learn about the changes you need to make when you migrate to Play 3.1, check out the [[Play 3.1 Migration Guide|Migration31]].

## Other Additions

### HTTP QUERY support in Play WS

Play WS now supports the [HTTP QUERY method](https://www.rfc-editor.org/rfc/rfc10008) for requests carrying a safe, idempotent query body. The new `query(...)` APIs are available to both Scala and Java users.

### Generating the router as Java source code

The sbt plugin can now generate the router, the reverse router and the JavaScript reverse router as Java source code instead of Scala, with `routesLang := play.routes.compiler.Language.JAVA` in `build.sbt`. The generated routes then only need the Java compiler, which helps builds that combine Java with other JVM languages such as Kotlin. Play itself still depends on the Scala library, and Twirl templates and other Scala sources still need the Scala compiler. Scala source code stays the default. Java generation requires Java types and expressions in the routes file and changes a few things for Scala callers of the reverse router; see [[Router source language|JavaRouting#Router-source-language]] for details.

### Selenide based test browser

Play's test browser (`TestBrowser`, used by `WithBrowser`) is now backed by [Selenide](https://selenide.org) instead of the archived FluentLenium project. This brings current Selenium (4.54) and HtmlUnit (5.x) versions, and with them support for current browsers and a fix for [CVE-2023-26119](https://nvd.nist.gov/vuln/detail/CVE-2023-26119). The commonly used browser methods like `goTo`, `url`, `pageSource`, `el` and `$` (including `$(...).click()` and `$(...).fill().with(...)`) keep working, elements are now Selenide elements which wait until they are ready, and `browser.selenide()` gives access to the complete Selenide API. Next to `HTMLUNIT` and `FIREFOX`, there are now also `CHROME`, `EDGE` and `SAFARI` constants to select the browser, and Chrome, Edge and Firefox run headless with `-Dselenide.headless=true`. The browser dependencies (Selenide, Selenium's browser drivers and HtmlUnit) are now opt-in: tests that use the test browser add them with the new `playTestBrowser` dependency, and all other tests no longer pull them in. See the [[migration guide|Migration31#FluentLenium-has-been-replaced-by-Selenide]] for details.

### Splitting evolutions without escaping semicolons

Evolution scripts can now contain comment lines like `-- !split-semicolon: never`, which change on which semicolons Play splits the following lines into statements. That keeps e.g. the body of a stored procedure together without escaping its semicolons as `;;`, and `-- !split-semicolon: last` only splits on semicolons that end a line. See [[Evolutions scripts|Evolutions#Evolutions-scripts]] for details.

Play Ebean 9 uses this for the evolution scripts it generates, so that they now also work with Ebean's stored procedures on MySQL, MariaDB and SQL Server, its triggers for `@History`, and Oracle's PL/SQL blocks for sequences. If a production database already uses such a generated script, see the [[migration guide|Migration31#Play-Ebean-9-writes-generated-evolution-scripts-differently]] before you upgrade Play Ebean.

### Overriding scope annotations with `NoScope`

Play modules can now override a scope annotation such as `@Singleton` when using Guice, including on classes from libraries. With the new `play.inject.guice.NoScope` marker, `bind[Hello].to[EnglishHello].in[NoScope]` in Scala or `bindClass(Hello.class).to(EnglishHello.class).in(NoScope.class)` in Java constructs a new `EnglishHello` each time Guice supplies `Hello`, even when `EnglishHello` is annotated with `@Singleton`. Direct lookups of `EnglishHello` keep that key's own scope. Alternatively, `bind[EnglishHello].toSelf.in[NoScope]` suppresses the implementation type's own scope annotation. See the [[Scala|ScalaDependencyInjection#Unscoped-Guice-bindings]] and [[Java|JavaDependencyInjection#Unscoped-Guice-bindings]] dependency injection documentation for details.

### `~run` works again

Since sbt 1.3, `~run` didn't react to file changes, because Play's `run` blocked sbt's watch loop. Now `~run` works with sbt 1 and sbt 2: it starts the development server and compiles changed sources, templates, routes and configuration, including those of dependency projects, as soon as you save them. The application still loads or reloads on the next request. See [[Using sbt features|PlayConsole#Using-sbt-features]] for details.

### Typed request and forwarded metadata

Play now keeps the selected remote identity, direct transport connection, and effective request scheme and authority as separate typed values. The model supports RFC 7239 unknown and obfuscated identities, retained forwarding paths and `by` nodes, trusted forwarded hosts and schemes, endpoint ports, and identity-aware IP filtering.

Forwarded-header parsing and trust handling have also been strengthened, including atomic validation of recognized RFC 7239 parameters and explicit opt-in handling for common `X-Forwarded-*` layouts. See [[Typed request and forwarded metadata|RequestMetadataHighlights31]] for the complete overview and [[Request metadata and forwarded-header migration|RequestMetadataMigration31]] for upgrade instructions.

### WebSocket Compression

The Play Pekko HTTP and Netty server backends now support WebSocket compression using the RFC 7692 `permessage-deflate` extension.

Compression is enabled by default and is negotiated during the WebSocket handshake when the client offers `permessage-deflate` in the `Sec-WebSocket-Extensions` header. Applications can disable WebSocket compression for all server backends with:

```hocon
play.server.websocket.compression.enabled = false
```

Common tuning options are available under `play.server.websocket.compression`, including an outbound message-size threshold, the compression level, preferred client window size, context-takeover behavior, and the decompression allocation limit. By default, the allocation limit follows `play.server.websocket.frame.maxLength`. The Netty backend also exposes Netty-specific settings under `play.server.netty.websocket.compression.perMessageDeflate`, including `allowServerWindowSize`, `serverWindowSize`, and `memLevel`.

Applications can also keep compression enabled globally and disable it for a single accepted WebSocket by returning `WebSocket.Accepted` with `compressionEnabled = false`.

For finer control, `WebSocket.Accepted` accepts a per-message compression selector. The selector can use the final outbound message, its uncompressed payload length, and the configured threshold result to override the threshold for individual messages.

For more details, see the [[Scala WebSocket documentation|ScalaWebSockets#Configuring-WebSocket-compression]] and [[Java WebSocket documentation|JavaWebSockets#Configuring-WebSocket-compression]].

### WebSocket Subprotocol Selection

Play now lets applications explicitly select the WebSocket subprotocol that is sent back in the successful `101 Switching Protocols` response.

Previously, WebSocket handlers could inspect the incoming `Sec-WebSocket-Protocol` request header and decide whether to accept or reject the connection, but the accepted `WebSocket` only returned a flow. This meant the server backend decided which subprotocol to announce, which made it difficult to support clients that offer multiple protocols, such as:

```http
Sec-WebSocket-Protocol: graphql-ws, graphql-transport-ws
```

Applications can now return a `WebSocket.Accepted` value from the new `acceptWithOptions` or `acceptOrResultWithOptions` APIs and include the selected subprotocol:

Scala
: ```scala
WebSocket.acceptWithOptions[String, String] { request =>
  WebSocket.Accepted(flow, subprotocol = Some("graphql-transport-ws"))
}
```

Java
: ```java
WebSocket.Text.acceptWithOptions(request ->
  new WebSocket.Accepted<>(flow, "graphql-transport-ws"));
```

This is useful for protocols where the client and server need to agree on an application-level WebSocket protocol during the opening handshake. Existing `accept` and `acceptOrResult` handlers keep their previous behavior.

The selected subprotocol must be one offered by the client. Selecting any other value is an application error that Play passes to the configured `HttpErrorHandler` without completing the upgrade; the default response is HTTP 500.

For more details, see the [[Scala WebSocket documentation|ScalaWebSockets#Selecting-a-WebSocket-subprotocol]] and [[Java WebSocket documentation|JavaWebSockets#Selecting-a-WebSocket-subprotocol]].

### WebSocket Handshake Headers, Cookies, and Sessions

`WebSocket.Accepted` now supports adding custom headers, cookies, and session data to the successful `101 Switching Protocols` response:

Scala
: ```scala
WebSocket.acceptWithOptions[String, String] { request =>
  WebSocket
    .Accepted(flow)
    .withHeaders("X-WebSocket-Trace" -> request.id.toString)
    .withCookies(Cookie("ws-session", "connected", httpOnly = true))
    .withSession(request.session + ("websocket" -> "connected"))
}
```

Java
: ```java
WebSocket.Text.acceptWithOptions(request ->
  new WebSocket.Accepted<>(flow)
    .withHeader("X-WebSocket-Trace", request.id().toString())
    .withCookies(Cookie.builder("ws-session", "connected").withHttpOnly(true).build())
    .addingToSession(request, "websocket", "connected"));
```

This is useful for applications that need to attach handshake metadata, for example trace identifiers, cookies, or session updates, while still using Play's WebSocket handling. These headers, cookies, and session updates are sent only with the opening handshake response. Connection and framing headers, and all `Sec-WebSocket-*` headers, remain controlled by Play.

For more details, see the [[Scala WebSocket documentation|ScalaWebSockets#Setting-WebSocket-handshake-response-options]] and [[Java WebSocket documentation|JavaWebSockets#Setting-WebSocket-handshake-response-options]].

### Bounded WebSocket Closing Handshakes

After Play sends a WebSocket Close frame, it now waits up to three seconds for the peer's Close acknowledgement before terminating the connection. This prevents a peer that ignores the closing handshake, or continues sending Ping and Pong frames, from keeping the connection open until the HTTP idle timeout.

The timeout starts when Play emits the Close frame, is not extended by subsequent traffic, and also suppresses Play's periodic WebSocket keep-alive frames while the connection is closing. It is shared by the Netty and Pekko HTTP backends and can be configured with a positive finite duration:

```hocon
play.server.websocket.closeTimeout = 3 seconds
```

Graceful server shutdown now starts a closing handshake for every open WebSocket using status `1001` (Going Away). Play waits for each peer's Close acknowledgement up to the same timeout before terminating the remaining connection. The framework-generated `1001` is sent only to the peer; the application's input stream completes normally without receiving it as a `CloseMessage`.

### WebSocket Abnormal Closure Status

Play now reports abnormal WebSocket connection loss to raw WebSocket handlers with close status `1006`.

Previously, if the underlying connection disappeared without a WebSocket Close frame, for example because the network connection was lost or an idle timeout closed the transport, raw `WebSocket.accept[Message, Message]` handlers could see the stream complete without a close message. Play now emits a `CloseMessage` with status code `1006` to application code before completing the stream.

The synthetic `1006` status generated by Play for abnormal termination is never sent to the remote peer as a WebSocket Close frame. It is only used as the application-visible status for a connection that closed abnormally without receiving a Close frame. Application-provided `CloseMessage(Some(1006), ...)` values remain passed through with a warning for compatibility, as described in the [[migration guide|Migration31#WebSocket-Close-frame-handling-is-more-RFC-compliant]]. This behavior follows [RFC 6455 section 7.1.5](https://datatracker.ietf.org/doc/html/rfc6455#section-7.1.5) and the reserved close code definition in [section 7.4.1](https://datatracker.ietf.org/doc/html/rfc6455#section-7.4.1).
