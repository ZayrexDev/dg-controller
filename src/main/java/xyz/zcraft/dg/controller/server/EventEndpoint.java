package xyz.zcraft.dg.controller.server;

import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.zcraft.dg.controller.backend.BackendClient;
import xyz.zcraft.dg.controller.data.Operation;
import xyz.zcraft.dg.controller.handler.EventParser;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;

public record EventEndpoint(EventParser parser, BackendClient backend) {
    private static final Logger LOG = LoggerFactory.getLogger(EventEndpoint.class);
    private static final int MAX_BODY = 16 * 1024;

    public void handle(Context ctx) throws IOException {
        byte[] data = ctx.req().getInputStream().readNBytes(MAX_BODY + 1);
        if (data.length > MAX_BODY) {
            ctx.status(413);
            return;
        }
        List<Operation> operations;
        try {
            operations = parser.parse(data);
        } catch (IllegalArgumentException | IOException ex) {
            ctx.status(400);
            return;
        }
        HttpResponse<byte[]> response = null;
        try {
            for (var operation : operations) {
                response = backend.send(operation);
                if (response.statusCode() >= 400) {
                    LOG.warn("Backend returned {} for {}", response.statusCode(), operation.op());
                    break;
                }
                LOG.info("Forwarded {} to Backend, HTTP {}", operation.op(), response.statusCode());
            }
            if (response == null) {
                ctx.status(500);
                return;
            }
            ctx.status(response.statusCode());
            if (response.body().length > 0) {
                ctx.contentType(response.headers().firstValue("Content-Type").orElse("application/json"));
                ctx.result(response.body());
            }
        } catch (IOException ex) {
            LOG.warn("Backend communication failed", ex);
            ctx.status(502);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            ctx.status(503);
        }
    }
}
