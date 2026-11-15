package buildcraft.energy.worldgen.structure;

import buildcraft.fabric.BCRegistries;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
//? if >= 26.4 {
/*import net.minecraft.world.level.levelgen.structure.templatesystem.CornerConstraint;
*///?}
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Jigsaw pool element that marks placed {@code buildcraftenergy:oil} for vanilla fluid post-processing. */
public final class OilDepositPoolElement extends SinglePoolElement {
   private static final Identifier OIL_BLOCK_ID = BCRegistries.id("buildcraftenergy", "oil");

   public static final MapCodec<OilDepositPoolElement> CODEC = RecordCodecBuilder.mapCodec(
      //? if >= 26.4 {
      /*instance -> instance.group(templateCodec(), processorsCodec(), projectionCodec(), overrideLiquidSettingsCodec(), cornerConstraintCodec())
         .apply(instance, OilDepositPoolElement::new)
      *///?} else {
      instance -> instance.group(templateCodec(), processorsCodec(), projectionCodec(), overrideLiquidSettingsCodec())
         .apply(instance, OilDepositPoolElement::new)
      //?}
   );

   private OilDepositPoolElement(
      Either<Identifier, StructureTemplate> template,
      Holder<StructureProcessorList> processors,
      StructureTemplatePool.Projection projection,
      //? if >= 26.4 {
      /*Optional<LiquidSettings> overrideLiquidSettings,
      Optional<CornerConstraint> cornerConstraint
   ) {
      super(template, processors, projection, overrideLiquidSettings, cornerConstraint);
   }
      *///?} else {
      Optional<LiquidSettings> overrideLiquidSettings
   ) {
      super(template, processors, projection, overrideLiquidSettings);
   }
   //?}

   public static Function<StructureTemplatePool.Projection, OilDepositPoolElement> of(
      String location,
      Holder<StructureProcessorList> processors
   ) {
      return projection -> new OilDepositPoolElement(Either.left(Identifier.parse(location)), processors, projection, Optional.empty()
         //? if >= 26.4 {
         /*, Optional.empty()
         *///?}
      );
   }

   @Override
   public boolean place(
      StructureTemplateManager structureTemplateManager,
      WorldGenLevel level,
      StructureManager structureManager,
      ChunkGenerator generator,
      BlockPos position,
      BlockPos referencePos,
      Rotation rotation,
      BoundingBox chunkBB,
      RandomSource random,
      LiquidSettings liquidSettings,
      boolean keepJigsaws
   ) {
      if (!super.place(structureTemplateManager, level, structureManager, generator, position, referencePos, rotation, chunkBB, random, liquidSettings, keepJigsaws)) {
         return false;
      }

      // Jigsaw places with update flag 18 (skips WorldGenRegion auto-mark). Scan the chunk slice for
      // actually placed oil — template lists use wrong anchor (ZERO) and miss processor-moved Y.
      Block oil = BuiltInRegistries.BLOCK.getOptional(OIL_BLOCK_ID).orElse(null);
      if (oil == null) {
         return true;
      }

      for (int cx = chunkBB.minX() >> 4; cx <= chunkBB.maxX() >> 4; cx++) {
         for (int cz = chunkBB.minZ() >> 4; cz <= chunkBB.maxZ() >> 4; cz++) {
            ChunkAccess chunk = level.getChunk(cx, cz);
            for (int y0 = chunkBB.minY(); y0 <= chunkBB.maxY(); y0 = (y0 | 15) + 1) {
               int sectionIndex = chunk.getSectionIndex(y0);
               if (sectionIndex < 0 || sectionIndex >= chunk.getSectionsCount()) {
                  continue;
               }

               LevelChunkSection section = chunk.getSection(sectionIndex);
               if (section.hasOnlyAir() || !section.maybeHas(s -> s.getBlock() == oil)) {
                  continue;
               }

               for (int x = Math.max(chunkBB.minX(), cx << 4); x <= Math.min(chunkBB.maxX(), (cx << 4) + 15); x++) {
                  for (int y = y0; y <= Math.min(chunkBB.maxY(), y0 | 15); y++) {
                     for (int z = Math.max(chunkBB.minZ(), cz << 4); z <= Math.min(chunkBB.maxZ(), (cz << 4) + 15); z++) {
                        if (section.getBlockState(x & 15, y & 15, z & 15).getBlock() == oil) {
                           //? if >= 26.2 {
                           chunk.markPosForPostProcessing(new BlockPos(x, y, z));
                           //?} else {
                           /*chunk.markPosForPostprocessing(new BlockPos(x, y, z));
                           *///?}
                        }
                     }
                  }
               }
            }
         }
      }

      return true;
   }

   @Override
   public StructurePoolElementType<?> getType() {
      return BCEnergyStructures.OIL_DEPOSIT_POOL_ELEMENT;
   }
}
