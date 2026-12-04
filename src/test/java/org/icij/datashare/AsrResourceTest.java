package org.icij.datashare;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.codestory.http.filters.basic.BasicAuthFilter;
import net.codestory.rest.FluentRestTest;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.fest.assertions.Assertions.assertThat;

public class AsrResourceTest implements FluentRestTest {
    private static final String AVAILABLE_MODELS_PATH = "/available-models.json";
    private static final String USER_ID = "foo";
    private static final String PROJECT = USER_ID + "-datashare";

    @ClassRule
    public static ProdWebServerRule server = new ProdWebServerRule();
    @Rule
    public TemporaryFolder tmpFolder = new TemporaryFolder();
    private PropertiesProvider propertiesProvider;

    @Override
    public int port() {
        return server.port();
    }

    @Before
    public void setUp() {
        Properties props = new Properties();
        props.setProperty("artifactDir", tmpFolder.getRoot().getAbsolutePath());
        propertiesProvider = new PropertiesProvider(props);
        server.configure(routes -> routes
                .add(new AsrResource(AVAILABLE_MODELS_PATH, propertiesProvider))
                .filter(new BasicAuthFilter("/api", "ds", DatashareUser.singleUser(USER_ID))));
    }

    @Test
    public void test_get_models_returns_200() {
        // WHEN
        var response = get("/api/asr/models").withPreemptiveAuthentication(USER_ID, "null");

        // THEN
        response.should().respond(200).haveType("application/json");
    }

    @Test
    public void test_get_models_returns_languages_and_models() throws Exception {
        // WHEN
        String body = get("/api/asr/models")
                .withPreemptiveAuthentication(USER_ID, "null")
                .response().content();
        Map<String, List<String>> models = new ObjectMapper().readValue(body, new TypeReference<>() {});

        // THEN
        assertThat(models.get("en")).contains("foo");
        assertThat(models.get("fr")).contains("bar");
    }

    @Test
    public void test_get_unknown_route_returns_404() {
        // WHEN
        var response = get("/api/asr/unknown").withPreemptiveAuthentication(USER_ID, "null");

        // THEN
        response.should().respond(404);
    }

    @Test
    public void test_transcribe_route_is_gone() {
        // WHEN/THEN
        post("/api/asr/transcribe", "{}")
                .withPreemptiveAuthentication(USER_ID, "null")
                .should().respond(404);
    }

    @Test
    public void test_get_transcription_returns_200() throws IOException {
        // GIVEN
        String docId = "abcdef1234567890abcdef1234567890";
        String transcription = "{\"transcripts\":[{\"text\":\"hello\"}],\"confidence\":0.95}";
        Path transcriptionDir = Path.of(tmpFolder.getRoot().getAbsolutePath(),
                PROJECT, docId.substring(0, 2), docId.substring(2, 4), docId);
        Files.createDirectories(transcriptionDir);
        Files.writeString(transcriptionDir.resolve("transcription.json"), transcription);

        // WHEN/THEN
        get("/api/asr/transcription/" + PROJECT + "/" + docId)
                .withPreemptiveAuthentication(USER_ID, "null")
                .should().respond(200).haveType("application/json").contain("hello");
    }

    @Test
    public void test_get_transcription_returns_404_when_not_found() {
        // WHEN/THEN
        get("/api/asr/transcription/" + PROJECT + "/abcdef1234567890abcdef1234567890")
                .withPreemptiveAuthentication(USER_ID, "null")
                .should().respond(404);
    }

    @Test
    public void test_get_transcription_returns_400_for_invalid_doc_id() {
        // WHEN/THEN
        get("/api/asr/transcription/" + PROJECT + "/ab")
                .withPreemptiveAuthentication(USER_ID, "null")
                .should().respond(400);
    }

    @Test
    public void test_get_transcription_returns_401_for_unauthorized_project() {
        // WHEN/THEN
        get("/api/asr/transcription/other-project/abcdef1234567890abcdef1234567890")
                .withPreemptiveAuthentication(USER_ID, "null")
                .should().respond(401);
    }
}
