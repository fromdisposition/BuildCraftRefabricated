/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.robotics.client.render;

import buildcraft.lib.client.render.GeometrySink;
import buildcraft.robotics.entity.EntityRobot;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class RenderRobot extends EntityRenderer<EntityRobot, RobotRenderState> {
   private final ItemModelResolver itemModelResolver;

   public RenderRobot(EntityRendererProvider.Context context) {
      super(context);
      this.itemModelResolver = context.getItemModelResolver();
   }

   @Override
   public RobotRenderState createRenderState() {
      return new RobotRenderState();
   }

   @Override
   public void extractRenderState(EntityRobot entity, RobotRenderState state, float partialTick) {
      super.extractRenderState(entity, state, partialTick);
      state.texture = entity.getTexture();
      state.energy = entity.getEnergyFraction();
      state.aimYaw = entity.getRenderAimYaw();
      ItemStack held = entity.getRenderItem();
      this.itemModelResolver.updateForTopItem(
         state.heldItemState, held == null ? ItemStack.EMPTY : held, ItemDisplayContext.GROUND, entity.level(), null, entity.getId()
      );
   }

   @Override
   public void submit(RobotRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
      int light = state.lightCoords;
      RobotRenderGeometry.renderBody(state.texture, state.energy, state.aimYaw, light, poseStack, GeometrySink.collector(collector));
      if (!state.heldItemState.isEmpty()) {
         poseStack.pushPose();
         RobotRenderGeometry.applyHeldItemTransform(poseStack, state.aimYaw);
         state.heldItemState.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
         poseStack.popPose();
      }
   }
}
