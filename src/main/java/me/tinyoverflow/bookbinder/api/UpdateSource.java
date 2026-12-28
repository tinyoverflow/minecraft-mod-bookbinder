package me.tinyoverflow.bookbinder.api;

/**
 * Where Bookbinder looks for new versions of a mod: at the releases of a repository on GitHub.
 */
public final class UpdateSource {
    /** Where {@code fabric.mod.json} usually is in a repository. */
    public static final String METADATA = "src/main/resources/fabric.mod.json";

    private final String repository;
    private final String modrinth;
    private final String metadata;

    private UpdateSource(String repository, String modrinth, String metadata) {
        this.repository = repository;
        this.modrinth = modrinth;
        this.metadata = metadata;
    }

    /** @param repository owner and name, for example {@code someone/their-mod} */
    public static UpdateSource github(String repository) {
        if (!repository.matches("[A-Za-z0-9-]{1,39}/[\\w.-]{1,100}") || repository.matches(".*/\\.\\.?")) throw new IllegalArgumentException("Not a repository on GitHub: " + repository);
        return new UpdateSource(repository, null, METADATA);
    }

    /**
     * Also links to Modrinth, as soon as the same version is there.
     *
     * @param project id or name in the address of the project
     */
    public UpdateSource withModrinth(String project) {
        if (!project.matches("[A-Za-z0-9_-]{1,64}")) throw new IllegalArgumentException("Not a project on Modrinth: " + project);
        return new UpdateSource(repository, project, metadata);
    }

    /**
     * For repositories where {@code fabric.mod.json} is not at {@link #METADATA}.
     * It is read at the tag of a release, and {@code depends.minecraft} in it says which versions of the game the release is for.
     *
     * @param path from the root of the repository, for example {@code fabric/src/main/resources/fabric.mod.json}
     */
    public UpdateSource withMetadata(String path) {
        if (!path.matches("[\\w.-]+(/[\\w.-]+)*") || path.matches("(.*/)?\\.\\.?(/.*)?")) throw new IllegalArgumentException("Not a path in a repository: " + path);
        return new UpdateSource(repository, modrinth, path);
    }

    /** Owner and name. */
    public String getRepository() { return repository; }

    /** Null without a project there. */
    public String getModrinth() { return modrinth; }

    public String getMetadata() { return metadata; }
}
