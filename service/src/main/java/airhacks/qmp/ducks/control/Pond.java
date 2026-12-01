package airhacks.qmp.ducks.control;

import static java.lang.System.Logger.Level.INFO;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import airhacks.qmp.ducks.entity.Duck;
import io.quarkus.runtime.Startup;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.Json;
import jakarta.json.JsonObject;

/**
 * In-memory store of ducks, keyed by id. Seeded from the classpath resource {@code ducks/ducks.json}.
 */
@Startup
@ApplicationScoped
public class Pond {

    static System.Logger LOG = System.getLogger(Pond.class.getName());
    static final String FOLDER = "ducks/";
    static final Pattern IMAGE_NAME = Pattern.compile("[A-Za-z0-9_-]+\\.(png|jpg|jpeg|gif|svg|webp)");

    final Map<Integer, Duck> ducks = new ConcurrentHashMap<>();
    final AtomicInteger sequence = new AtomicInteger();

    @PostConstruct
    void seed() {
        try (var stream = resource(FOLDER + "ducks.json")) {
            if (stream == null)
                return;
            Json.createReader(stream).readArray().stream()
                    .map(JsonObject.class::cast)
                    .map(Duck::fromJSON)
                    .forEach(this::add);
            LOG.log(INFO, "seeded " + this.ducks.size() + " ducks");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public List<Duck> all() {
        return List.copyOf(this.ducks.values());
    }

    public Optional<Duck> find(int id) {
        return Optional.ofNullable(this.ducks.get(id));
    }

    public Duck add(Duck duck) {
        var stored = duck.hasId() ? duck : duck.withId(this.nextId());
        this.sequence.accumulateAndGet(stored.id(), Math::max);
        this.ducks.put(stored.id(), stored);
        return stored;
    }

    public boolean remove(int id) {
        return this.ducks.remove(id) != null;
    }

    /**
     * @return the duck's picture from the classpath; empty when the duck, its image name, or the file is missing
     */
    public Optional<InputStream> image(int id) {
        return this.imagePath(id).map(Pond::resource);
    }

    public boolean hasImage(int id) {
        return this.imagePath(id)
                .map(path -> Thread.currentThread().getContextClassLoader().getResource(path) != null)
                .orElse(false);
    }

    Optional<String> imagePath(int id) {
        return this.find(id)
                .map(Duck::image)
                .filter(name -> IMAGE_NAME.matcher(name).matches())
                .map(name -> FOLDER + name);
    }

    int nextId() {
        int id;
        do {
            id = this.sequence.incrementAndGet();
        } while (this.ducks.containsKey(id));
        return id;
    }

    static InputStream resource(String path) {
        return Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
    }
}
