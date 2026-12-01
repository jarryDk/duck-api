package airhacks.qmp.ducks.entity;

import jakarta.json.Json;
import jakarta.json.JsonObject;

/**
 * @param id positive identifier; {@code 0} until the duck is stored
 * @param image file name of the duck's picture in the classpath folder {@code ducks/}, e.g. {@code id_001.png}
 */
public record Duck(int id, String name, String color, int age, String image) {

    public Duck {
        if (name == null || name.isBlank())
            throw new IllegalArgumentException("a duck needs a name");
        if (age < 0)
            throw new IllegalArgumentException("a duck cannot be younger than 0");
    }

    public static Duck fromJSON(JsonObject json) {
        return new Duck(
                json.getInt("id", 0),
                json.getString("name", null),
                json.getString("color", "yellow"),
                json.getInt("age", 0),
                json.getString("image", ""));
    }

    public Duck withId(int id) {
        return new Duck(id, this.name, this.color, this.age, this.image);
    }

    public boolean hasId() {
        return this.id > 0;
    }

    public JsonObject toJSON() {
        var builder = Json.createObjectBuilder()
                .add("name", this.name)
                .add("color", this.color)
                .add("age", this.age)
                .add("image", this.image);
        if (this.hasId())
            builder.add("id", this.id);
        return builder.build();
    }
}
