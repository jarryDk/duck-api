package airhacks.qmp.ducks.boundary;

import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("ducks")
@RegisterRestClient(configKey = "base_uri")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public interface DucksResourceClient {

    @GET
    JsonArray all();

    @GET
    @Path("{id}")
    Response find(@PathParam("id") int id);

    @GET
    @Path("{id}/image")
    @Produces("image/*")
    Response image(@PathParam("id") int id);

    @POST
    Response add(JsonObject duck);

    @DELETE
    @Path("{id}")
    Response remove(@PathParam("id") int id);
}
