/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.chunkload;

import buildcraft.lib.BCLibConfig;
import buildcraft.lib.misc.PositionUtil;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class ChunkLoaderManager {
   private static final Map<ServerLevel, Map<BlockPos, Set<ChunkPos>>> CLAIMS = new WeakHashMap<>();

   private ChunkLoaderManager() {
   }

   public static <T extends BlockEntity & IChunkLoadingTile> void loadChunksForTile(T tile) {
      if (!canLoadFor(tile)) {
         releaseChunksFor(tile);
      } else if (tile.getLevel() instanceof ServerLevel serverLevel) {
         Set<ChunkPos> wanted = getChunksToLoad(tile);
         Set<ChunkPos> previous;
         synchronized (CLAIMS) {
            Map<BlockPos, Set<ChunkPos>> claims = CLAIMS.computeIfAbsent(serverLevel, l -> new HashMap<>());
            previous = claims.put(tile.getBlockPos().immutable(), wanted);
         }

         for (ChunkPos chunk : wanted) {
            setForced(serverLevel, chunk, true);
         }

         if (previous != null) {
            for (ChunkPos chunk : previous) {
               if (!wanted.contains(chunk) && !isClaimed(serverLevel, chunk)) {
                  setForced(serverLevel, chunk, false);
               }
            }
         }
      }
   }

   public static <T extends BlockEntity & IChunkLoadingTile> void releaseChunksFor(T tile) {
      if (tile.getLevel() instanceof ServerLevel serverLevel) {
         Set<ChunkPos> toRelease = getChunksToLoad(tile);
         synchronized (CLAIMS) {
            Map<BlockPos, Set<ChunkPos>> claims = CLAIMS.get(serverLevel);
            Set<ChunkPos> previous = claims == null ? null : claims.remove(tile.getBlockPos());
            if (previous != null) {
               toRelease.addAll(previous);
            }
         }

         for (ChunkPos chunk : toRelease) {
            if (!isClaimed(serverLevel, chunk)) {
               setForced(serverLevel, chunk, false);
            }
         }
      }
   }

   private static boolean isClaimed(ServerLevel level, ChunkPos chunk) {
      synchronized (CLAIMS) {
         Map<BlockPos, Set<ChunkPos>> claims = CLAIMS.get(level);
         if (claims != null) {
            for (Set<ChunkPos> claimed : claims.values()) {
               if (claimed.contains(chunk)) {
                  return true;
               }
            }
         }
         return false;
      }
   }

   private static void setForced(ServerLevel serverLevel, ChunkPos chunk, boolean add) {
      //? if >= 26.1 {
      serverLevel.setChunkForced(chunk.x(), chunk.z(), add);
      //?} else {
      /*serverLevel.setChunkForced(chunk.x, chunk.z, add);
      *///?}
   }

   public static <T extends BlockEntity & IChunkLoadingTile> Set<ChunkPos> getChunksToLoad(T tile) {
      Set<ChunkPos> chunksToLoad = tile.getChunksToLoad();
      Set<ChunkPos> chunkPoses = new HashSet<>(chunksToLoad != null ? chunksToLoad : Collections.emptyList());
      chunkPoses.add(PositionUtil.chunkContaining(tile.getBlockPos()));
      return chunkPoses;
   }

   private static boolean canLoadFor(IChunkLoadingTile tile) {
      return BCLibConfig.chunkLoadingLevel.get().canLoad(tile.getLoadType());
   }
}
