package io.kiota.quarkus.it;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;

import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.data.SpanData;

@Path("")
public class ExporterResource {
    @Inject
    InMemorySpanExporter inMemorySpanExporter;

    @GET
    @Path("/reset")
    public Response reset() {
        inMemorySpanExporter.reset();
        return Response.ok().build();
    }

    @GET
    @Path("/export")
    public List<Map<String, Object>> export() {
        return inMemorySpanExporter.getFinishedSpanItems()
                .stream()
                .filter(sd -> !sd.getName().contains("export") && !sd.getName().contains("reset"))
                .map(ExporterResource::toMap)
                .collect(Collectors.toList());
    }

    // SpanData has no stable JSON shape: Jackson 3 serializes its attributes as a bean
    private static Map<String, Object> toMap(SpanData spanData) {
        Map<String, Object> attributes = new HashMap<>();
        spanData.getAttributes().forEach((key, value) -> attributes.put(key.getKey(), value));
        Map<String, Object> span = new HashMap<>();
        span.put("name", spanData.getName());
        span.put("kind", spanData.getKind().name());
        span.put("spanId", spanData.getSpanId());
        span.put("parentSpanId", spanData.getParentSpanId());
        span.put("attributes", attributes);
        return span;
    }

    @ApplicationScoped
    static class InMemorySpanExporterProducer {
        @Produces
        @Singleton
        InMemorySpanExporter inMemorySpanExporter() {
            return InMemorySpanExporter.create();
        }
    }
}
