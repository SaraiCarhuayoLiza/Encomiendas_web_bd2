package com.rutasur;

import com.rutasur.config.PasswordHasher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void seedHashesMatchExpectedPasswords() {
        assertTrue(hasher.matches("admin123",
                "65536:AECn1KGLAAxljWtX6a0puA==:kVjjyW8yahq6GbH9+aLm6l1ZLSyrW4w1fvOCtkPTC8M="));
        assertFalse(hasher.matches("wrongpass",
                "65536:AECn1KGLAAxljWtX6a0puA==:kVjjyW8yahq6GbH9+aLm6l1ZLSyrW4w1fvOCtkPTC8M="));

        String[] clientHashes = {
                "65536:n4wzFBk/tJ0o3z8sWbkFJw==:Vs62utHge59YyE+NJ1xFJWOgyj/conshSoVoA9wXwQk=",
                "65536:BtICNVlY25PEmLzCm+RlcA==:Vj/WdZ31Qdj4qQPE6AdFUovogC9WQApsntjmX2/IIA0=",
                "65536:xKn9NDzlLJBJkow77DT/Xg==:dKohTxjqiKT883/u/PBxbOyvVm+D9FlByl5/sr8Qj/A=",
                "65536:PqhFpsm5Sjpb8xbXvOCCRw==:C1TPYo9+kV8RYx4j4a8CFTVTunzbCbBS0qBJwOXuQAE=",
                "65536:QABCEKlmir6f1lyHdo6zhA==:euy+nsM0uL8q+1IE+GIssLFcopWQiL1KHchr3TSL2l4=",
                "65536:9gA5RVgj6vZd/Cp+WbhWAw==:z2vnjJ8SYqKmyvSaQ+Q03zEJjdOcyVyg+/+x0Tq/H+A="
        };

        for (String h : clientHashes) {
            assertTrue(hasher.matches("cliente123", h));
        }
    }
}
