package meteordevelopment.meteorclient.addons;

/** Minimal counterpart of Meteor's GitHub repo descriptor. */
public final class GithubRepo {
    private final String owner;
    private final String name;
    private final String branch;
    private final String accessToken;

    public GithubRepo(String owner, String name, String branch) {
        this(owner, name, branch, null);
    }

    public GithubRepo(String owner, String name) {
        this(owner, name, "master", null);
    }

    public GithubRepo(String owner, String name, String branch, String accessToken) {
        this.owner = owner;
        this.name = name;
        this.branch = branch;
        this.accessToken = accessToken;
    }

    public String getOwnerName() {
        return owner + "/" + name;
    }

    public String owner() {
        return owner;
    }

    public String name() {
        return name;
    }

    public String branch() {
        return branch;
    }

    public String accessToken() {
        return accessToken;
    }
}
