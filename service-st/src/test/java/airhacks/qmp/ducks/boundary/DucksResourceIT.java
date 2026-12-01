package airhacks.qmp.ducks.boundary;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonObject;

@QuarkusTest
public class DucksResourceIT {

    @Inject
    @RestClient
    DucksResourceClient rut;

    @Test
    public void seededDucks() {
        var ids = this.rut.all().stream()
                .map(JsonObject.class::cast)
                .map(duck -> duck.getInt("id"))
                .toList();
        assertThat(ids).contains(1, 2, 3, 4);

        var mallory = this.rut.find(1).readEntity(JsonObject.class);
        assertThat(mallory.getString("color")).isEqualTo("green");
        assertThat(mallory.getString("image")).isEqualTo("id_1.png");
        assertThat(mallory.getString("imageUrl")).endsWith("/ducks/1/image");
    }

    @Test
    public void imageUrlServesThePicture() throws Exception {
        var imageUrl = this.rut.find(2).readEntity(JsonObject.class).getString("imageUrl");
        var response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create(imageUrl)).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("image/png");
        assertThat(response.body()).isNotEmpty();
    }

    @Test
    public void seededImage() {
        var response = this.rut.image(1);
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getMediaType().toString()).isEqualTo("image/png");
        assertThat(response.readEntity(byte[].class)).isNotEmpty();
    }

    @Test
    public void lifecycle() {
        var duck = Json.createObjectBuilder()
                .add("name", "duke")
                .add("color", "green")
                .add("age", 30)
                .add("image", "https://duke.example/duke.png")
                .build();

        var created = this.rut.add(duck);
        assertThat(created.getStatus()).isEqualTo(201);
        var location = created.getLocation().getPath();
        var id = Integer.parseInt(location.substring(location.lastIndexOf('/') + 1));

        var found = this.rut.find(id);
        assertThat(found.getStatus()).isEqualTo(200);
        var body = found.readEntity(JsonObject.class);
        assertThat(body.getString("name")).isEqualTo("duke");
        assertThat(body.getInt("age")).isEqualTo(30);
        assertThat(body.containsKey("imageUrl")).isFalse();

        assertThat(this.rut.image(id).getStatus()).isEqualTo(404);
        assertThat(this.rut.remove(id).getStatus()).isEqualTo(204);
        assertThat(this.rut.find(id).getStatus()).isEqualTo(404);
    }

    @Test
    public void namelessDuckIsRejected() {
        var duck = Json.createObjectBuilder().add("color", "yellow").build();
        assertThat(this.rut.add(duck).getStatus()).isEqualTo(400);
    }

    @Test
    public void negativeAgeIsRejected() {
        var duck = Json.createObjectBuilder().add("name", "benjamin").add("age", -1).build();
        assertThat(this.rut.add(duck).getStatus()).isEqualTo(400);
    }
}
