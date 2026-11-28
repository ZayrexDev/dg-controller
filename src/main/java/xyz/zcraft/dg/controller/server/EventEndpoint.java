package xyz.zcraft.dg.controller.server;

import io.javalin.http.Context;
import xyz.zcraft.dg.controller.backend.BackendClient;
import xyz.zcraft.dg.controller.data.Operation;
import xyz.zcraft.dg.controller.handler.EventParser;

import java.io.IOException;

public record EventEndpoint(EventParser parser, BackendClient backend) {
    private static final int MAX_BODY = 16 * 1024;

    public void handle(Context ctx) throws IOException {
        byte[] data = ctx.req().getInputStream().readNBytes(MAX_BODY + 1);
        if (data.length > MAX_BODY) {
            ctx.status(413);
            return;
        }
        Operation operation;
        try {
            operation = parser.parse(data);
        } catch (IllegalArgumentException | IOException ex) {
            ctx.status(400);
            return;
        }
        try {
            var response = backend.send(operation);
            ctx.status(response.statusCode());
            if (response.body().length > 0) {
                ctx.contentType(response.headers().firstValue("Content-Type").orElse("application/json"));
                ctx.result(response.body());
            }
        } catch (IOException ex) {
            ctx.status(502);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            ctx.status(503);
        }
    }
}
