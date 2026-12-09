/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.client.render;

//? if >= 1.21.10 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
//? if < 1.21.10 {
/*import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
//? if >= 26.4 {
/*import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant;
*///?}
//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.rendertype.RenderType;
*///?}
import net.minecraft.resources.Identifier;

public final class BCLibRenderTypes {
   //? if >= 26.4 {
   /*// 26.4 builds debug pipelines per OIT stage from a variant; this is vanilla's debug_quads with the LED's z-layering.
   private static final RenderType LED = RenderType.create(
      "buildcraft:led",
      RenderSetup.builder(stage -> RenderPipelines.debugPrimitive(new RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, stage)))
         .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
         .createRenderSetup()
   );
   *///?} else if >= 1.21.11 {
   private static final RenderType LED = RenderType.create(
      "buildcraft:led",
      RenderSetup.builder(RenderPipelines.DEBUG_QUADS)
         .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
         //? if >= 26.3 {
         .setOitPipelines(RenderPipelines.OIT_DEBUG_QUADS)
         //?}
         .createRenderSetup()
   );
   //?} else if >= 1.21.10 {
   /*// 1.21.10 uses the legacy RenderType.create(name, bufferSize[, crumbling, sort], pipeline, CompositeState) API;
   // RenderSetup / RenderTypes / the rendertype.* package do not exist yet there.
   private static final RenderType LED = RenderType.create(
      "buildcraft:led", 1536, RenderPipelines.DEBUG_QUADS,
      RenderType.CompositeState.builder().setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING).createCompositeState(false)
   );
   *///?} else {
   /*// 1.21.1 predates RenderPipeline: build render types the classic way (VertexFormat + ShaderStateShard).
   // LED mirrors vanilla debug_filled_box (POSITION_COLOR, position-color shader, translucent).
   // BuildCraft's RenderPartCube emits 4 vertices per face in quad winding, so these use QUADS mode.
   // (Vanilla debug_filled_box is TRIANGLE_STRIP with a special vertex order; copying that mode here turned
   // the LED cubes into a single connected triangle strip — the long green/red smear between LEDs.)
   private static final RenderType LED = RenderType.create(
      "buildcraft:led", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
      RenderType.CompositeState.builder()
         .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
         // POLYGON_OFFSET_LAYERING (glPolygonOffset) biases depth toward the camera independent of distance,
         // the standard fix for a quad coplanar with the machine face. VIEW_OFFSET_Z_LAYERING was too weak
         // and z-fought; this removes the need for the old positional epsilon nudge in LedRenderUtil.
         .setLayeringState(RenderStateShard.POLYGON_OFFSET_LAYERING)
         .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
         .createCompositeState(false)
   );
   *///?}

   public static RenderType led() {
      return LED;
   }

   public static RenderType debugFilled() {
      //? if >= 1.21.11 {
      return RenderTypes.debugFilledBox();
      //?} else {
      /*return RenderType.debugFilledBox();
      *///?}
   }

   public static RenderType debugQuads() {
      //? if >= 1.21.11 {
      return RenderTypes.debugQuads();
      //?} else {
      /*return RenderType.debugQuads();
      *///?}
   }

   public static RenderType entityCutout(Identifier texture) {
      //? if >= 1.21.11 {
      return RenderTypes.entityCutout(texture);
      //?} else {
      /*return RenderType.entityCutout(texture);
      *///?}
   }

   public static RenderType entityTranslucent(Identifier texture) {
      //? if >= 1.21.11 {
      return RenderTypes.entityTranslucent(texture);
      //?} else {
      /*return RenderType.entityTranslucent(texture);
      *///?}
   }

   public static RenderType entitySolid(Identifier texture) {
      //? if >= 1.21.11 {
      return RenderTypes.entitySolid(texture);
      //?} else {
      /*return RenderType.entitySolid(texture);
      *///?}
   }

   //? if >= 1.21.10 {
   public static RenderType secondaryBlockOutline() {
      //? if >= 26.4 {
      /*// 26.4 dropped the dedicated type; vanilla's high-contrast pass now draws plain lines.
      return RenderTypes.lines();
      *///?} else if >= 1.21.11 {
      return RenderTypes.secondaryBlockOutline();
      //?} else {
      /*return RenderType.secondaryBlockOutline();
      *///?}
   }

   public static RenderType blockOutline(boolean highContrast) {
      //? if >= 26.3 {
      if (highContrast) {
         return RenderTypes.linesDepthBias();
      }

      return Minecraft.getInstance().gameRenderer.useImprovedTransparency() ? RenderTypes.linesTranslucentNoDepthWrite() : RenderTypes.linesTranslucent();
      //?} else {
      /*return lines();
      *///?}
   }
   //?}

   //? if >= 1.21.11 {
   public static float blockOutlineWidth() {
      //? if >= 26.2 {
      return Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
      //?} else if >= 26.1 {
      /*return Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
      *///?} else {
      /*return Minecraft.getInstance().getWindow().getAppropriateLineWidth();
      *///?}
   }
   //?}

   public static RenderType lines() {
      //? if >= 1.21.11 {
      return RenderTypes.lines();
      //?} else {
      /*return RenderType.lines();
      *///?}
   }

   public static RenderType entityTranslucentEmissive(Identifier texture) {
      //? if >= 1.21.11 {
      return RenderTypes.entityTranslucentEmissive(texture);
      //?} else {
      /*return RenderType.entityTranslucentEmissive(texture);
      *///?}
   }

   public static RenderType blockScreenEffect(Identifier texture) {
      //? if >= 1.21.11 {
      return RenderTypes.blockScreenEffect(texture);
      //?} else if >= 1.21.10 {
      /*return RenderType.blockScreenEffect(texture);
      *///?} else {
      /*// 1.21.1 has no blockScreenEffect render type; a textured translucent type stands in (used only by
      // the in-fluid screen overlay, itself gated on 1.21.1).
      return RenderType.entityTranslucent(texture);
      *///?}
   }

   public static RenderType entityCutoutCull(Identifier texture) {
      //? if >= 26.1 {
      return RenderTypes.entityCutoutCull(texture);
      //?} else if >= 1.21.11 {
      /*// 1.21.x entityCutout is already back-face culled; entityCutoutNoCull is the non-culled variant.
      return RenderTypes.entityCutout(texture);
      *///?} else {
      /*return RenderType.entityCutout(texture);
      *///?}
   }

   public static RenderType translucentItemSheet() {
      //? if >= 1.21.11 {
      return Sheets.translucentBlockItemSheet();
      //?} else {
      /*// 1.21.10 has only translucentItemSheet() and it is already bound to the BLOCK atlas
      // (the item/block translucent sheet split happened in 1.21.11).
      return Sheets.translucentItemSheet();
      *///?}
   }

   public static RenderType cutoutBlockSheet() {
      //? if >= 26.2 {
      return Sheets.cutoutBlockItemSheet();
      //?} else {
      /*return Sheets.cutoutBlockSheet();
      *///?}
   }

   public static RenderType translucentBlockSheet() {
      //? if >= 26.2 {
      return Sheets.translucentBlockItemSheet();
      //?} else if >= 26.1 {
      /*return Sheets.translucentBlockSheet();
      *///?} else if >= 1.21.11 {
      /*// 1.21.11 translucentBlockItemSheet() is the BLOCK-atlas translucent type.
      return Sheets.translucentBlockItemSheet();
      *///?} else if >= 1.21.10 {
      /*// 1.21.10 only has translucentItemSheet(), already bound to the BLOCK atlas.
      return Sheets.translucentItemSheet();
      *///?} else {
      /*return Sheets.translucentCullBlockSheet();
      *///?}
   }

   private BCLibRenderTypes() {
   }
}
