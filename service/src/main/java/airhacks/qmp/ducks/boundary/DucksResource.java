package airhacks.qmp.ducks.boundary;

import java.net.URI;
import java.net.URLConnection;

import airhacks.qmp.ducks.control.Pond;
import airhacks.qmp.ducks.entity.Duck;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

@Path("ducks")
@ApplicationScoped
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class DucksResource {

    @Inject
    Pond pond;

    @Context
    UriInfo uriInfo;

    @GET
    public Response all() {
        var ducks = this.pond.all().stream()
                .map(this::toJSON)
                .collect(Json::createArrayBuilder, (builder, duck) -> builder.add(duck), (a, b) -> a.addAll(b))
                .build();
        return Response.ok(ducks).build();
    }

    @GET
    @Path("{id}")
    public Response find(@PathParam("id") int id) {
        return this.pond.find(id)
                .map(this::toJSON)
                .map(Response::ok)
                .orElseThrow(() -> new NotFoundException("no duck with id " + id))
                .build();
    }

    @GET
    @Path("{id}/image")
    @Produces("image/*")
    public Response image(@PathParam("id") int id) {
        var duck = this.pond.find(id).orElseThrow(() -> new NotFoundException("no duck with id " + id));
        var image = this.pond.image(id).orElseThrow(() -> new NotFoundException("no image for duck " + id));
        var type = URLConnection.guessContentTypeFromName(duck.image());
        return Response.ok(image, type == null ? MediaType.APPLICATION_OCTET_STREAM : type).build();
    }

    // @POST
    // public Response add(JsonObject json) {
    //     Duck duck;
    //     try {
    //         duck = Duck.fromJSON(json);
    //     } catch (IllegalArgumentException e) {
    //         throw new BadRequestException(e.getMessage());
    //     }
    //     var stored = this.pond.add(duck);
    //     return Response.created(URI.create("ducks/" + stored.id())).build();
    // }

    // @DELETE
    // @Path("{id}")
    // public Response remove(@PathParam("id") int id) {
    //     if (!this.pond.remove(id))
    //         throw new NotFoundException("no duck with id " + id);
    //     return Response.noContent().build();
    // }

    /**
     * Adds an absolute {@code imageUrl} pointing to {@link #image(int)} when the duck's picture exists.
     */
    JsonObject toJSON(Duck duck) {
        var json = duck.toJSON();
        if (!this.pond.hasImage(duck.id()))
            return json;
        var imageUrl = this.uriInfo.getBaseUriBuilder()
                .path(DucksResource.class)
                .path(DucksResource.class, "image")
                .build(duck.id());
        return Json.createObjectBuilder(json)
                .add("imageUrl", imageUrl.toString())
                .build();
    }
}
