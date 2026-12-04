package org.icij.datashare;

import org.icij.datashare.tasks.InvalidTaskArgs;
import org.icij.datashare.tasks.TaskSpec;
import org.icij.datashare.user.User;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class AsrTaskSpec implements TaskSpec {
    static final String ASR_WORKFLOW = "asr.transcription";
    static final String ASR_GROUP = "Python";

    @Override
    public String name() {
        return ASR_WORKFLOW;
    }

    @Override
    public Optional<String> group() {
        return Optional.of(ASR_GROUP);
    }

    @Override
    public List<String> projects(Map<String, Object> args) {
        return args.get("project") instanceof String project && !project.isBlank() ? List.of(project) : List.of();
    }

    @Override
    public Map<String, Object> prepare(Map<String, Object> args, User user) throws InvalidTaskArgs {
        Object project = args.get("project");
        if (!(project instanceof String p) || p.isBlank()) {
            throw new InvalidTaskArgs("missing project");
        }
        Object docs = args.get("docs");
        if (docs == null) {
            throw new InvalidTaskArgs("missing docs");
        }
        Object language = args.get("language");
        if (!(language instanceof String l) || l.isBlank()) {
            throw new InvalidTaskArgs("missing language");
        }

        Map<String, Object> taskArgs = new HashMap<>();
        taskArgs.put("project", p);
        taskArgs.put("docs", docs);
        taskArgs.put("language", toDatashareLanguage(l));
        if (args.containsKey("model")) {
            if (!(args.get("model") instanceof String model)) {
                throw new InvalidTaskArgs("invalid model");
            }
            taskArgs.put("config", AsrConfig.fromModel(model));
        }
        taskArgs.put("batch_size", args.getOrDefault("batch_size", 2));
        return taskArgs;
    }

    static String toDatashareLanguage(String isoCode) {
        return Locale.forLanguageTag(isoCode).getDisplayLanguage(Locale.ENGLISH).toUpperCase();
    }
}
