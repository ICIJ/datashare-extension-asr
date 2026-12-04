package org.icij.datashare;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import net.codestory.http.Context;
import net.codestory.http.annotations.Get;
import net.codestory.http.annotations.Prefix;
import net.codestory.http.payload.Payload;
import org.icij.datashare.user.User;
import org.icij.datashare.utils.JsonPayload;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Singleton
@Prefix("/api/asr")
public class AsrResource {
    public static final String AVAILABLE_MODELS_PATH = "/available-models.json";
    static final String TRANSCRIPTION_FILENAME = "transcription.json";
    private final String availableModels;
    private final PropertiesProvider propertiesProvider;

    record ErrorResponse(String error) {}

    @Inject
    public AsrResource(PropertiesProvider propertiesProvider) {
        this(AVAILABLE_MODELS_PATH, propertiesProvider);
    }

    AsrResource(String resourcePath, PropertiesProvider propertiesProvider) {
        this.availableModels = loadAvailableModels(resourcePath);
        this.propertiesProvider = propertiesProvider;
    }

    @Get("/models")
    public Payload getModels() {
        return availableModels.isEmpty() ? new Payload(503) : new Payload("application/json", availableModels);
    }

    @Get("/transcription/:project/:docId")
    public Payload getTranscription(String project, String docId, Context context) {
        User user = (User) context.currentUser();
        if (!user.isGranted(project)) {
            throw new net.codestory.http.errors.UnauthorizedException();
        }

        String artifactDir = propertiesProvider.get("artifactDir").orElse(null);
        if (artifactDir == null) {
            return new JsonPayload(503, new ErrorResponse("artifact directory is not configured"));
        }

        if (!docId.matches("[A-Za-z0-9]{4,}")) {
            return new JsonPayload(400, new ErrorResponse("invalid document id"));
        }
        Path transcriptionPath = Path.of(artifactDir, project, docId.substring(0, 2), docId.substring(2, 4), docId,
                                         TRANSCRIPTION_FILENAME);

        if (!Files.exists(transcriptionPath)) {
            return new Payload(404);
        }

        try {
            String content = Files.readString(transcriptionPath);
            return new Payload("application/json", content);
        } catch (IOException e) {
            return new JsonPayload(500, new ErrorResponse("failed to read transcription"));
        }
    }

    private static String loadAvailableModels(String resourcePath) {
        try (InputStream stream = AsrResource.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                return "";
            }
            return new String(stream.readAllBytes()).replaceAll("\\s+", "");
        } catch (IOException e) {
            return "";
        }
    }

}
