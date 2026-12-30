package com.lycoris.tectonic.content.compendium.book;

import com.lycoris.tectonic.content.drill.DrillStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public record BookDrill(GlobalPos pos, DrillState state, DrillStatus status, String ore, int motherX, int motherZ,
                        float perHour, float su, long lastSeen) {
    public BookKey claim() {
        return new BookKey(pos.dimension().location(), motherX, motherZ);
    }

    public BookDrill withState(DrillState next) {
        return new BookDrill(pos, next, status, ore, motherX, motherZ, perHour, su, lastSeen);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", pos.dimension().location().toString());
        tag.putLong("pos", pos.pos().asLong());
        tag.putString("state", state.name());
        tag.putString("status", status.name());
        tag.putString("ore", ore);
        tag.putInt("mother_x", motherX);
        tag.putInt("mother_z", motherZ);
        tag.putFloat("per_hour", perHour);
        tag.putFloat("su", su);
        tag.putLong("last_seen", lastSeen);
        return tag;
    }

    static BookDrill load(CompoundTag tag) {
        GlobalPos pos = GlobalPos.of(BookTags.level(ResourceLocation.parse(tag.getString("dimension"))),
                BlockPos.of(tag.getLong("pos")));
        String state = tag.getString("state");
        DrillState known = DrillState.UNLOADED;
        for (DrillState value : DrillState.values()) {
            if (value.name().equals(state)) known = value;
        }
        return new BookDrill(pos, known, DrillStatus.fromName(tag.getString("status")), tag.getString("ore"),
                tag.getInt("mother_x"), tag.getInt("mother_z"), tag.getFloat("per_hour"), tag.getFloat("su"),
                tag.getLong("last_seen"));
    }
}
