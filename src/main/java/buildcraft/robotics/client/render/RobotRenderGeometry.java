/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.robotics.client.render;

import buildcraft.lib.client.model.ModelUtil;
import buildcraft.lib.client.model.ModelUtil.UvFaceData;
import buildcraft.lib.client.model.MutableQuad;
import buildcraft.lib.client.render.BCLibRenderTypes;
import buildcraft.lib.client.render.GeometrySink;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

public final class RobotRenderGeometry {
   private static final Identifier OVERLAY_SIDE = tex(Identifier.fromNamespaceAndPath("buildcraftrobotics", "entities/overlay_side"));
   private static final Identifier OVERLAY_BOTTOM = tex(Identifier.fromNamespaceAndPath("buildcraftrobotics", "entities/overlay_bottom"));
   private static final float RADIUS = 0.25F;
   private static final Vector3f CENTER = new Vector3f(0.0F, 0.0F, 0.0F);
   private static final Vector3f EXTENT = new Vector3f(RADIUS, RADIUS, RADIUS);
   // Built once and shared across robots/frames to avoid allocating per-frame; safe because the geometry is drawn
   // sequentially on the render thread and MutableQuad.render() transforms into scratch, never the stored geometry.
   private static final MutableQuad[] FACES = buildFaces();

   private RobotRenderGeometry() {
   }

   /** Texture ids travel over synched data as {@code entities/<name>}; a render type needs the resolved file
    * location, so expand to {@code textures/<name>.png} like a vanilla entity texture. */
   public static Identifier tex(Identifier logical) {
      return Identifier.fromNamespaceAndPath(logical.getNamespace(), "textures/" + logical.getPath() + ".png");
   }

   public static void renderBody(Identifier texture, float energy, float aimYaw, int light, PoseStack poseStack, GeometrySink sink) {
      poseStack.pushPose();
      poseStack.translate(0.0, 0.25, 0.0);
      poseStack.rotate(Axis.YP.rotationDegrees(-aimYaw));
      sink.submit(poseStack, BCLibRenderTypes.entityCutout(tex(texture)), (pose, buffer) -> renderFaces(pose, buffer, 1.0F, light));
      if (energy > 0.01F) {
         float alpha = Math.max(0.1F, Math.min(1.0F, energy));
         sink.submit(poseStack, BCLibRenderTypes.entityTranslucentEmissive(OVERLAY_SIDE), (pose, buffer) -> renderFaces(pose, buffer, alpha, light));
         sink.submit(poseStack, BCLibRenderTypes.entityTranslucentEmissive(OVERLAY_BOTTOM), (pose, buffer) -> renderFaces(pose, buffer, 1.0F, light));
      }

      poseStack.popPose();
   }

   public static void applyHeldItemTransform(PoseStack poseStack, float aimYaw) {
      poseStack.translate(0.0, 0.25, 0.0);
      poseStack.rotate(Axis.YP.rotationDegrees(-aimYaw));
      poseStack.translate(-0.4, 0.0, 0.0);
      poseStack.rotate(Axis.YP.rotationDegrees(135.0F));
      poseStack.scale(0.8F, 0.8F, 0.8F);
   }

   public static void renderFaces(Pose pose, VertexConsumer buffer, float alpha, int light) {
      for (MutableQuad face : FACES) {
         face.colourf(1.0F, 1.0F, 1.0F, alpha).lighti(light).render(pose, buffer);
      }
   }

   private static MutableQuad[] buildFaces() {
      Direction[] dirs = Direction.values();
      MutableQuad[] faces = new MutableQuad[dirs.length];

      for (int i = 0; i < dirs.length; i++) {
         faces[i] = ModelUtil.createFace(dirs[i], CENTER, EXTENT, uvFor(dirs[i]));
      }

      return faces;
   }

   private static UvFaceData uvFor(Direction face) {
      switch (face) {
         case DOWN:
            return uv(16, 0, 24, 8);
         case UP:
            return uv(8, 0, 16, 8);
         case NORTH:
            return uv(8, 8, 16, 16);
         case SOUTH:
            return uv(24, 8, 32, 16);
         case WEST:
            return uv(0, 8, 8, 16);
         case EAST:
         default:
            return uv(16, 8, 24, 16);
      }
   }

   private static UvFaceData uv(int u0, int v0, int u1, int v1) {
      return new UvFaceData(u0 / 64.0F, v0 / 32.0F, u1 / 64.0F, v1 / 32.0F);
   }
}
