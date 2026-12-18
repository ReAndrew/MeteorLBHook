/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.renderer.packer;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;

public class GuiTexture {
    private final List<TextureRegion> regions = new ArrayList<>(2);
    public final Identifier resource;
    meteordevelopment.meteorclient.renderer.Texture atlas;
    public meteordevelopment.meteorclient.renderer.Texture atlas() { return atlas; }

    public GuiTexture() { resource = null; }

    public GuiTexture(Identifier resource) {
        this.resource = resource;
        var region = new TextureRegion(1, 1);
        region.x2 = region.y2 = 1;
        add(region);
    }

    public String label() {
        if (resource == null) return null;
        var path = resource.getPath();
        return path.substring(path.lastIndexOf('/') + 1).replaceFirst("\\.[^.]+$", "").replace('_', ' ');
    }

    void add(TextureRegion region) {
        regions.add(region);
    }

    public TextureRegion get(double width, double height) {
        double targetDiagonal = Math.sqrt(width * width + height * height);

        double closestDifference = Double.MAX_VALUE;
        TextureRegion closestRegion = null;

        for (TextureRegion region : regions) {
            double difference = Math.abs(targetDiagonal - region.diagonal);

            if (difference < closestDifference) {
                closestDifference = difference;
                closestRegion = region;
            }
        }

        return closestRegion;
    }
}
