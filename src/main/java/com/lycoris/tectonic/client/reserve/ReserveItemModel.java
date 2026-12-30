package com.lycoris.tectonic.client.reserve;

import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModItems;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ReserveItemModel implements BakedModel {
    private final BakedModel fallbackModel;
    private final ItemOverrides overrides = new ItemOverrides() {
        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            return new ResolvedReserveItemModel(modelOf(targetStack(stack)));
        }
    };

    public ReserveItemModel(BakedModel fallbackModel) {
        this.fallbackModel = fallbackModel;
    }

    static ItemStack targetStack(ItemStack reserveStack) {
        ResourceLocation targetId = reserveStack.get(ModDataComponents.RESERVE_TARGET.get());
        ItemStack target = targetId == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(targetId)
                .filter(item -> item != ModItems.RESERVE_ITEM.get())
                .map(ItemStack::new)
                .orElse(ItemStack.EMPTY);
        if (target.isEmpty() || modelOf(target).isCustomRenderer()) return new ItemStack(Items.BARRIER);
        return target;
    }

    static BakedModel modelOf(ItemStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getItemRenderer().getItemModelShaper().getItemModel(stack);
        return model == null ? minecraft.getModelManager().getMissingModel() : model;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction direction, RandomSource random) {
        return fallbackModel.getQuads(state, direction, random);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return fallbackModel.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return fallbackModel.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return fallbackModel.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return fallbackModel.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return fallbackModel.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }

    private static final class ResolvedReserveItemModel implements BakedModel {
        private final BakedModel targetModel;

        private ResolvedReserveItemModel(BakedModel targetModel) {
            this.targetModel = targetModel;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction direction, RandomSource random) {
            return List.of();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return targetModel.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return targetModel.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return targetModel.usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return true;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return targetModel.getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {
            return ItemTransforms.NO_TRANSFORMS;
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }
}
