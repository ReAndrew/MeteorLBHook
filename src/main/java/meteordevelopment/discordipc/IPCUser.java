package meteordevelopment.discordipc;

/** Binary API type. The LiquidBounce transport does not expose a Discord user. */
public class IPCUser {
    public String id, username, discriminator, avatar, flags;
    public boolean bot;
    public int premium_type;
}
