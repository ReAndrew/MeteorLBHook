/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.settings;

import net.minecraft.nbt.CompoundTag;

public class LongSetting extends Setting<Long> {
    public final long min, max;

    private LongSetting(Builder builder) {
        super(builder.name, builder.description, builder.defaultValue, builder.onChanged,
                builder.onModuleActivated, builder.visible);
        min = builder.min;
        max = builder.max;
    }

    @Override protected Long parseImpl(String text) {
        try { return Long.parseLong(text.trim()); }
        catch (NumberFormatException ignored) { return null; }
    }

    @Override protected boolean isValueValid(Long value) {
        return value != null && value >= min && value <= max;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.putLong("value", get());
        return tag;
    }

    @Override public Long load(CompoundTag tag) {
        set(tag.getLongOr("value", defaultValue));
        return get();
    }

    public static class Builder extends SettingBuilder<Builder, Long, LongSetting> {
        private long min = Long.MIN_VALUE, max = Long.MAX_VALUE;

        public Builder() { super(0L); }
        public Builder min(long min) { this.min = min; return this; }
        public Builder max(long max) { this.max = max; return this; }
        public Builder range(long min, long max) {
            return min(Math.min(min, max)).max(Math.max(min, max));
        }

        @Override public LongSetting build() { return new LongSetting(this); }
    }
}
