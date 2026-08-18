package dev.tushar.projectgen;

import dev.tushar.projectgen.cli.ProjectGeneratorCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import picocli.CommandLine;

@RequiredArgsConstructor
@SpringBootApplication
public class ProjectGeneratorApplication implements CommandLineRunner, ExitCodeGenerator {

    private final ProjectGeneratorCommand projectGeneratorCommand;
    private int exitCode;

    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(ProjectGeneratorApplication.class, args)));
    }

    @Override
    public void run(String... args) {
        exitCode = new CommandLine(projectGeneratorCommand).execute(args);
    }

    @Override
    public int getExitCode() {
        return exitCode;
    }
}