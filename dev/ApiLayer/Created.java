package ApiLayer;

import org.springframework.http.ResponseEntity;

import java.net.URI;

/** The answer to a request that created something. */
public record Created(Object id) {
    static ResponseEntity<Created> at(String path, Object id) {
        return ResponseEntity.created(URI.create("/api/v1" + path + "/" + id)).body(new Created(id));
    }
}
