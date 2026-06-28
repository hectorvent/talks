package dev.hectorvent.vertx;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;

/**
 * A single verticle that serves a small web app on one event loop.
 *
 * Routes:
 *   GET /                  a minimal HTML landing page
 *   GET /api/hello         JSON greeting
 *   GET /api/hello/:name   JSON greeting for a path parameter
 */
public class MainVerticle extends AbstractVerticle {

  @Override
  public void start(Promise<Void> startPromise) {
    Router router = Router.router(vertx);

    router.get("/").handler(ctx -> ctx.response()
        .putHeader("content-type", "text/html; charset=utf-8")
        .end(landingPage()));

    router.get("/api/hello").handler(ctx -> ctx.json(
        new JsonObject().put("message", "Hello from Vert.x")));

    router.get("/api/hello/:name").handler(ctx -> ctx.json(
        new JsonObject().put("message", "Hello, " + ctx.pathParam("name") + "!")));

    int port = config().getInteger("http.port", 8080);
    vertx.createHttpServer()
        .requestHandler(router)
        .listen(port)
        .onSuccess(server -> {
          System.out.println("Vert.x web server listening on http://localhost:" + server.actualPort());
          startPromise.complete();
        })
        .onFailure(startPromise::fail);
  }

  private static String landingPage() {
    return """
        <!doctype html>
        <html lang="en">
          <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Vert.x Web Verticle</title>
          </head>
          <body style="font-family: system-ui, sans-serif; max-width: 40rem; margin: 4rem auto; line-height: 1.6;">
            <h1>It works.</h1>
            <p>One Vert.x verticle is serving this page on a single event loop, no thread per request.</p>
            <p>Try the JSON API:</p>
            <ul>
              <li><a href="/api/hello">/api/hello</a></li>
              <li><a href="/api/hello/santiago">/api/hello/santiago</a></li>
            </ul>
          </body>
        </html>
        """;
  }

  public static void main(String[] args) {
    Vertx.vertx().deployVerticle(new MainVerticle());
  }
}
