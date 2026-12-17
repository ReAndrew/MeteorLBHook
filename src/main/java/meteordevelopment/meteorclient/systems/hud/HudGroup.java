package meteordevelopment.meteorclient.systems.hud;

public record HudGroup(String title) {
    @Override
    public String toString() {
        return title;
    }
}
