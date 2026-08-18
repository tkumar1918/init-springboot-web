package dev.tushar.projectgen.cli;

import dev.tushar.projectgen.service.DownloaderService;
import dev.tushar.projectgen.service.UnzipService;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ProjectGeneratorCommandTest {

    @Test
    void buildsRequestBodyWithAllDefaults() {
        ProjectGeneratorCommand command = newCommand();
        new CommandLine(command).parseArgs();

        String body = command.buildRequestBody();

        Map<String, String> params = parseForm(body);
        assertThat(decode(params.get("groupId"))).isEqualTo("dev.tushar");
        assertThat(decode(params.get("artifactId"))).isEqualTo("shortify");
        assertThat(decode(params.get("name"))).isEqualTo("shortify");
        assertThat(decode(params.get("packaging"))).isEqualTo("jar");
        assertThat(decode(params.get("bootVersion"))).isEqualTo("3.5.0");
        assertThat(decode(params.get("javaVersion"))).isEqualTo("21");
        assertThat(decode(params.get("build"))).isEqualTo("maven");
        assertThat(decode(params.get("language"))).isEqualTo("java");
        assertThat(decode(params.get("dependencies")))
                .isEqualTo("web,devtools,data-jpa,lombok,security");
    }

    @Test
    void urlEncodesSpecialCharacters() {
        ProjectGeneratorCommand command = newCommand();
        new CommandLine(command).parseArgs(
                "--description=A cool, URL shortener: 100% working!",
                "--dependencies=web, data-jpa"
        );

        String body = command.buildRequestBody();

        Map<String, String> params = parseForm(body);
        // values are URL-encoded; verify round-trip via decoding
        assertThat(decode(params.get("description")))
                .isEqualTo("A cool, URL shortener: 100% working!");
        assertThat(decode(params.get("dependencies")))
                .isEqualTo("web, data-jpa");
    }

    @Test
    void handlesNullOptionValueGracefully() {
        ProjectGeneratorCommand command = newCommand();
        new CommandLine(command).parseArgs();

        // encode is defensive against nulls (e.g. explicitly unset options)
        assertThat(command.encode(null)).isEmpty();
        assertThat(command.encode("plain")).isEqualTo("plain");
        assertThat(command.encode("a b&c")).isEqualTo("a+b%26c");
    }

    private static ProjectGeneratorCommand newCommand() {
        DownloaderService downloader = mock(DownloaderService.class);
        UnzipService unzip = mock(UnzipService.class);
        return new ProjectGeneratorCommand(downloader, unzip);
    }

    private static Map<String, String> parseForm(String body) {
        Map<String, String> params = new LinkedHashMap<>();
        for (String pair : body.split("&")) {
            int idx = pair.indexOf('=');
            String key = idx > 0 ? pair.substring(0, idx) : pair;
            String value = idx > 0 ? pair.substring(idx + 1) : "";
            params.put(key, value);
        }
        return params;
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
