package org.icij.datashare;

import org.icij.datashare.policies.Role;
import org.icij.datashare.tasks.InvalidTaskArgs;
import org.icij.datashare.user.User;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.fest.assertions.Assertions.assertThat;
import static org.fest.assertions.MapAssert.entry;
import static org.junit.Assert.assertThrows;

public class AsrTaskSpecTest {
    private final AsrTaskSpec spec = new AsrTaskSpec();
    private final User user = new User("foo");

    private static Map<String, Object> args(Object... keyValues) {
        Map<String, Object> args = new HashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            args.put((String) keyValues[i], keyValues[i + 1]);
        }
        return args;
    }

    @Test
    public void test_name_group_and_role() {
        assertThat(spec.name()).isEqualTo("asr.transcription");
        assertThat(spec.group()).isEqualTo(Optional.of("Python"));
        assertThat(spec.requiredRole()).isEqualTo(Role.PROJECT_EDITOR);
    }

    @Test
    public void test_projects_returns_project() {
        assertThat(spec.projects(args("project", "foo-datashare"))).containsOnly("foo-datashare");
    }

    @Test
    public void test_projects_without_project_is_empty() {
        assertThat(spec.projects(args())).isEmpty();
        assertThat(spec.projects(args("project", " "))).isEmpty();
    }

    @Test
    public void test_projects_with_non_string_project_is_empty() {
        assertThat(spec.projects(args("project", 42))).isEmpty();
        assertThat(spec.projects(args("project", List.of("p")))).isEmpty();
    }

    @Test
    public void test_prepare_passes_args() throws Exception {
        Map<String, Object> prepared = spec.prepare(
                args("project", "p", "docs", List.of("doc1", "doc2"), "language", "en", "batch_size", 5), user);

        assertThat(prepared).includes(entry("project", "p"), entry("batch_size", 5));
        assertThat((List<?>) prepared.get("docs")).containsOnly("doc1", "doc2");
    }

    @Test
    public void test_prepare_accepts_query_string_docs() throws Exception {
        Map<String, Object> prepared = spec.prepare(args("project", "p", "docs", "*", "language", "en"), user);

        assertThat(prepared.get("docs")).isEqualTo("*");
    }

    @Test
    public void test_prepare_passes_query_object_docs_as_is() throws Exception {
        Map<String, Object> query = Map.of("query", Map.of("match_all", Map.of()));

        Map<String, Object> prepared = spec.prepare(args("project", "p", "docs", query, "language", "en"), user);

        assertThat(prepared.get("docs")).isEqualTo(query);
    }

    @Test
    public void test_prepare_drops_unknown_keys() throws Exception {
        Map<String, Object> prepared = spec.prepare(
                args("project", "p", "docs", List.of("d"), "language", "en", "foo", "bar"), user);

        assertThat(prepared.containsKey("foo")).isFalse();
    }

    @Test
    public void test_prepare_default_batch_size() throws Exception {
        assertThat(spec.prepare(args("project", "p", "docs", List.of("d"), "language", "en"), user)
                .get("batch_size")).isEqualTo(2);
    }

    @Test
    public void test_prepare_missing_project() {
        InvalidTaskArgs e = assertThrows(InvalidTaskArgs.class,
                () -> spec.prepare(args("docs", List.of("d"), "language", "en"), user));
        assertThat(e.getMessage()).isEqualTo("missing project");
    }

    @Test
    public void test_prepare_missing_docs() {
        InvalidTaskArgs e = assertThrows(InvalidTaskArgs.class,
                () -> spec.prepare(args("project", "p", "language", "en"), user));
        assertThat(e.getMessage()).isEqualTo("missing docs");
    }

    @Test
    public void test_prepare_missing_language() {
        InvalidTaskArgs e = assertThrows(InvalidTaskArgs.class,
                () -> spec.prepare(args("project", "p", "docs", List.of("d")), user));
        assertThat(e.getMessage()).isEqualTo("missing language");
    }

    @Test
    public void test_prepare_converts_language_to_datashare_format() throws Exception {
        assertThat(spec.prepare(args("project", "p", "docs", List.of("d"), "language", "en"), user)
                .get("language")).isEqualTo("ENGLISH");
    }

    @Test
    public void test_prepare_passes_model_inside_config() throws Exception {
        Map<String, Object> prepared = spec.prepare(
                args("project", "p", "docs", List.of("d"), "language", "en", "model", "parakeet"), user);

        assertThat(prepared.containsKey("model")).isFalse();
        assertThat(prepared.get("config")).isEqualTo(AsrConfig.fromModel("parakeet"));
    }

    @Test
    public void test_prepare_with_non_string_model_is_invalid() {
        InvalidTaskArgs e = assertThrows(InvalidTaskArgs.class,
                () -> spec.prepare(args("project", "p", "docs", List.of("d"), "language", "en", "model", 42), user));
        assertThat(e.getMessage()).isEqualTo("invalid model");
    }

    @Test
    public void test_prepare_without_model_has_no_config() throws Exception {
        assertThat(spec.prepare(args("project", "p", "docs", List.of("d"), "language", "en"), user)
                .containsKey("config")).isFalse();
    }

    @Test
    public void test_toDatashareLanguage() {
        assertThat(AsrTaskSpec.toDatashareLanguage("en")).isEqualTo("ENGLISH");
        assertThat(AsrTaskSpec.toDatashareLanguage("fr")).isEqualTo("FRENCH");
        assertThat(AsrTaskSpec.toDatashareLanguage("zh")).isEqualTo("CHINESE");
        assertThat(AsrTaskSpec.toDatashareLanguage("de")).isEqualTo("GERMAN");
    }
}
