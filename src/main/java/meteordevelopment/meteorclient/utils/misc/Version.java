package meteordevelopment.meteorclient.utils.misc;

/** Very small stand-in for Meteor's version holder. */
public class Version {
    private final int major;
    private final int minor;
    private final int patch;

    public Version(String version) {
        String[] parts = version.split("\\.");
        this.major = parseInt(parts, 0);
        this.minor = parseInt(parts, 1);
        this.patch = parseInt(parts, 2);
    }

    private static int parseInt(String[] parts, int index) {
        if (index >= parts.length) return 0;
        try {
            return Integer.parseInt(parts[index].replaceAll("\\D.*", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public int getMajor() {
        return major;
    }

    public int getMinor() {
        return minor;
    }

    public int getPatch() {
        return patch;
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch;
    }
}
