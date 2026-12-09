/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.robotics.client.render;

import buildcraft.lib.client.render.GeometrySink;
import buildcraft.robotics.entity.EntityRobot;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * 1.21.1 (versions/1.21.1) robot entity renderer: immediate-mode port of the shared render-state/submit BER.
 * Draws the robot body cube, the energy emissive overlays, and the held item (classic ItemRenderer), then
 * delegates to super for the name tag / shadow.
 */
public class RenderRobot extends EntityRenderer<EntityRobot> {
   public RenderRobot(EntityRendererProvider.Context context) {
      super(context);
   }

   @Override
   public Identifier getTextureLocation(EntityRobot entity) {
      return RobotRenderGeometry.tex(EntityRobot.DEFAULT_TEXTURE);
   }

   @Override
   public void render(EntityRobot entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
      float aimYaw = entity.getRenderAimYaw();
      RobotRenderGeometry.renderBody(entity.getTexture(), entity.getEnergyFraction(), aimYaw, light, poseStack, GeometrySink.of(buffers));
      ItemStack held = entity.getRenderItem();
      if (held != null && !held.isEmpty()) {
         poseStack.pushPose();
         RobotRenderGeometry.applyHeldItemTransform(poseStack, aimYaw);
         Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(held, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, poseStack, buffers, entity.level(), entity.getId());
         poseStack.popPose();
      }

      super.render(entity, entityYaw, partialTick, poseStack, buffers, light);
   }
}
